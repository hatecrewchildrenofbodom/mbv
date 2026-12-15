package com.example.brokervisualizer.simulation;

import com.example.brokervisualizer.config.SimulationConfig;
import com.example.brokervisualizer.events.EventLogger;
import com.example.brokervisualizer.events.SimulationEvent;
import com.example.brokervisualizer.graphics.MessageAnimator;
import com.example.brokervisualizer.model.Broker;
import com.example.brokervisualizer.model.Consumer;
import com.example.brokervisualizer.model.Message;
import com.example.brokervisualizer.model.MessageStatus;
import com.example.brokervisualizer.model.Producer;
import com.example.brokervisualizer.model.queue.MessageQueue;
import com.example.brokervisualizer.model.topic.Subscription;
import com.example.brokervisualizer.model.topic.Topic;
import com.example.brokervisualizer.statistics.SimulationStatistics;

import java.util.ArrayList;
import java.util.List;

/**
 * Основной механизм выполнения симуляции.
 *
 * Класс получает шаг модельного времени (уже умноженный на множитель скорости)
 * и последовательно продвигает всех участников:
 * производители создают сообщения, брокер принимает и распределяет их,
 * потребители обрабатывают полученное.
 *
 * Вся «физика» здесь — дискретные события на таймерах: у каждого производителя
 * свой интервал генерации, у каждого потребителя — время обработки. Визуальный
 * полёт сообщений реализован через объекты {@link MessageTransfer}: движок
 * создаёт их и отдаёт в {@code TransferSink} (их принимает аниматор), а по
 * завершении передачи аниматор возвращает их движку в
 * {@link #onTransferCompleted}, где применяются последствия прибытия.
 *
 * Важно: движок ничего не знает о координатах и рисовании — только о ключах
 * узлов сцены, по которым графическая часть сама находит точки.
 */
public class SimulationEngine {

    /** Приёмник создаваемых передач; реализуется аниматором через SimulationManager. */
    public interface TransferSink {
        void onTransferCreated(MessageTransfer transfer);
    }

    /** Приёмник чисто визуальных эффектов (вспышка потери, «поп» обработки). */
    public interface VisualSink {
        void onEffect(String nodeKey, MessageAnimator.EffectType type);
    }

    private final SimulationConfig config;
    private final SimulationStatistics statistics;
    private final EventLogger logger;

    /** Куда движок отправляет созданные передачи (по умолчанию — аниматор). */
    private TransferSink transferSink;

    /** Куда движок отправляет визуальные эффекты. */
    private VisualSink visualSink;

    private final Broker broker = new Broker();
    private final List<Producer> producers = new ArrayList<>();
    private final List<Consumer> consumers = new ArrayList<>();

    /** Текущее модельное время симуляции, с. */
    private double simTime;

    /** Счётчик уникальных номеров сообщений. */
    private long serial;

    public SimulationEngine(SimulationConfig config,
                            SimulationStatistics statistics,
                            EventLogger logger) {
        this.config = config;
        this.statistics = statistics;
        this.logger = logger;
    }

    public void setTransferSink(TransferSink transferSink) {
        this.transferSink = transferSink;
    }

    public void setVisualSink(VisualSink visualSink) {
        this.visualSink = visualSink;
    }

    /**
     * Пересборка сцены согласно текущей конфигурации: создание производителей,
     * потребителей и топологии брокера (очередь либо топик с подписками).
     */
    public void reset() {
        simTime = 0;
        serial = 0;
        broker.clear();
        producers.clear();
        consumers.clear();

        for (int i = 0; i < config.getProducerCount(); i++) {
            producers.add(new Producer(
                    i,
                    config.getProducerIntervalSec(),
                    this::nextId,
                    () -> simTime,
                    this::onMessageProduced));
        }
        for (int i = 0; i < config.getConsumerCount(); i++) {
            consumers.add(new Consumer(i, config.getProcessingTimeSec(), this::onMessageProcessed));
        }

        if (config.getMode() == SimulationConfig.Mode.QUEUE) {
            broker.addQueue("Queue", config.getQueueCapacity());
        } else {
            Topic topic = broker.addTopic("Topic");
            // в демонстрационных целях каждый потребитель подписывается на топик
            for (Consumer consumer : consumers) {
                topic.subscribe(consumer);
            }
        }
    }

    /**
     * Основной шаг симуляции. Порядок важен:
     * 1) производители, чтобы новые сообщения стартовали в этот же кадр;
     * 2) планирование доставок (раздача ожидающих сообщений свободным потребителям);
     * 3) потребители — продвижение обработки и освобождение занятых.
     */
    public void update(double dt) {
        simTime += dt;
        for (Producer producer : producers) {
            producer.update(dt);
        }
        dispatchPending();
        for (Consumer consumer : consumers) {
            consumer.update(dt);
        }
    }

    private long nextId() {
        return ++serial;
    }

    // ------------------------------------------------------------------
    // Производство сообщений
    // ------------------------------------------------------------------

    /** Колбэк производителя: создано новое сообщение, запускаем его к брокеру/топику. */
    private void onMessageProduced(Producer producer, Message message) {
        statistics.incrementSent();
        message.setStatus(MessageStatus.IN_FLIGHT);
        logger.log(simTime, SimulationEvent.Type.MESSAGE_CREATED, producer.getName(),
                "создано и отправлено \"" + message.getContent() + "\"");

        if (transferSink == null) {
            return;
        }
        boolean queueMode = config.getMode() == SimulationConfig.Mode.QUEUE;
        String targetKey = queueMode ? MessageTransfer.NODE_BROKER_IN : MessageTransfer.NODE_TOPIC;
        transferSink.onTransferCreated(new MessageTransfer(
                MessageTransfer.Kind.PRODUCER_SEND,
                MessageTransfer.producerNode(producer.getIndex()),
                targetKey,
                -1,
                message,
                config.getTransferDurationSec()));
    }

    // ------------------------------------------------------------------
    // Планирование доставок
    // ------------------------------------------------------------------

    /**
     * Раздаёт ожидающие сообщения свободным потребителям.
     *
     * Queue: сообщения выбираются из очереди FIFO; каждое уходит ровно
     * одному потребителю. Topic: каждое сообщение, лежащее в буфере подписки,
     * уходит именно своему подписчику, как только он освободится.
     */
    private void dispatchPending() {
        if (config.getMode() == SimulationConfig.Mode.QUEUE) {
            dispatchFromQueue();
        } else {
            dispatchFromSubscriptions();
        }
    }

    private void dispatchFromQueue() {
        MessageQueue queue = broker.getMainQueue();
        if (queue == null || transferSink == null) {
            return;
        }
        while (!queue.isEmpty()) {
            Consumer consumer = findAvailableConsumer();
            if (consumer == null) {
                break; // все потребители заняты — ждём
            }
            Message message = queue.poll();
            consumer.reserveIncoming();
            message.setStatus(MessageStatus.DELIVERING);
            transferSink.onTransferCreated(new MessageTransfer(
                    MessageTransfer.Kind.QUEUE_DISPATCH,
                    MessageTransfer.NODE_BROKER_OUT,
                    MessageTransfer.consumerNode(consumer.getIndex()),
                    consumer.getIndex(),
                    message,
                    config.getTransferDurationSec()));
        }
    }

    private void dispatchFromSubscriptions() {
        Topic topic = broker.getMainTopic();
        if (topic == null || transferSink == null) {
            return;
        }
        for (Subscription subscription : topic.getSubscriptions()) {
            while (subscription.pendingCount() > 0) {
                Consumer consumer = subscription.getConsumer();
                if (!consumer.isAvailable()) {
                    break; // подписчик занят — сообщение ждёт в буфере подписки
                }
                Message message = subscription.pollPending();
                consumer.reserveIncoming();
                message.setStatus(MessageStatus.DELIVERING);
                transferSink.onTransferCreated(new MessageTransfer(
                        MessageTransfer.Kind.TOPIC_DELIVERY,
                        MessageTransfer.NODE_TOPIC,
                        MessageTransfer.consumerNode(consumer.getIndex()),
                        consumer.getIndex(),
                        message,
                        config.getTransferDurationSec()));
            }
        }
    }

    private Consumer findAvailableConsumer() {
        for (Consumer consumer : consumers) {
            if (consumer.isAvailable()) {
                return consumer;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Завершение передач и обработки
    // ------------------------------------------------------------------

    /**
     * Колбэк аниматора: передача сообщения завершена. Здесь применяются
     * последствия прибытия сообщения в точку назначения.
     */
    public void onTransferCompleted(MessageTransfer transfer) {
        switch (transfer.getKind()) {
            case PRODUCER_SEND -> onProducerSendArrived(transfer);
            case QUEUE_DISPATCH, TOPIC_DELIVERY -> onMessageArrivedToConsumer(transfer);
        }
    }

    /** Сообщение от производителя прибыло к брокеру/топику. */
    private void onProducerSendArrived(MessageTransfer transfer) {
        Message message = transfer.getMessage();

        if (config.getMode() == SimulationConfig.Mode.QUEUE) {
            boolean accepted = broker.acceptToQueue(message);
            MessageQueue queue = broker.getMainQueue();
            if (accepted) {
                logger.log(simTime, SimulationEvent.Type.MESSAGE_QUEUED, broker.getName(),
                        "\"" + message.getContent() + "\" помещено в очередь ("
                                + queue.size() + "/" + queue.getCapacity() + ")");
            } else {
                loseMessage(message, broker.getName(),
                        "очередь переполнена (" + queue.getCapacity() + "), сообщение отклонено",
                        SimulationEvent.Type.QUEUE_REJECTED,
                        MessageTransfer.NODE_BROKER_IN);
            }
        } else {
            Topic topic = broker.getMainTopic();
            message.setTopicName(topic == null ? null : topic.getName());
            int audience = broker.publishToTopic(message);
            if (audience > 0) {
                logger.log(simTime, SimulationEvent.Type.MESSAGE_PUBLISHED, broker.getName(),
                        "\"" + message.getContent() + "\" опубликовано в " + topic.getName()
                                + ", подписчиков: " + audience);
            } else {
                loseMessage(message, broker.getName(),
                        "в " + (topic == null ? "топик" : topic.getName())
                                + " нет подписчиков, сообщение не доставлено",
                        SimulationEvent.Type.NO_SUBSCRIBERS,
                        MessageTransfer.NODE_TOPIC);
            }
        }
    }

    /** Сообщение прибыло к потребителю — начинается обработка. */
    private void onMessageArrivedToConsumer(MessageTransfer transfer) {
        int index = transfer.getToIndex();
        if (index < 0 || index >= consumers.size()) {
            return;
        }
        Consumer consumer = consumers.get(index);
        consumer.assign(transfer.getMessage());
        logger.log(simTime, SimulationEvent.Type.MESSAGE_DELIVERED, consumer.getName(),
                "получено \"" + transfer.getMessage().getContent() + "\", идёт обработка");
    }

    /** Колбэк потребителя: обработка завершена. */
    private void onMessageProcessed(Consumer consumer, Message message) {
        message.setStatus(MessageStatus.PROCESSED);
        statistics.incrementDelivered();
        logger.log(simTime, SimulationEvent.Type.MESSAGE_PROCESSED, consumer.getName(),
                "обработано \"" + message.getContent() + "\"");

        // отметим статистику соответствующей подписки (режим Topic)
        Topic topic = broker.getMainTopic();
        if (topic != null) {
            for (Subscription subscription : topic.getSubscriptions()) {
                if (subscription.getConsumer() == consumer) {
                    subscription.incrementProcessed();
                    break;
                }
            }
        }

        if (visualSink != null) {
            visualSink.onEffect(MessageTransfer.consumerNode(consumer.getIndex()),
                    MessageAnimator.EffectType.PROCESSED_POP);
        }
    }

    /** Общая процедура потери сообщения: статус, статистика, журнал, эффект. */
    private void loseMessage(Message message, String component, String reason,
                             SimulationEvent.Type type, String effectNodeKey) {
        message.setStatus(MessageStatus.LOST);
        statistics.incrementLost();
        logger.log(simTime, type, component,
                "\"" + message.getContent() + "\" потеряно: " + reason);
        if (visualSink != null) {
            visualSink.onEffect(effectNodeKey, MessageAnimator.EffectType.LOST_BURST);
        }
    }

    // ------------------------------------------------------------------
    // Данные для отрисовки и статистики
    // ------------------------------------------------------------------

    /** Сколько сообщений прямо сейчас ожидает (в очереди или в буферах подписок). */
    public int getCurrentQueuedCount() {
        return config.getMode() == SimulationConfig.Mode.QUEUE
                ? broker.getQueuedCount()
                : broker.getPendingCount();
    }

    public Broker getBroker() {
        return broker;
    }

    public List<Producer> getProducers() {
        return producers;
    }

    public List<Consumer> getConsumers() {
        return consumers;
    }

    public MessageQueue getMainQueue() {
        return broker.getMainQueue();
    }

    public Topic getMainTopic() {
        return broker.getMainTopic();
    }

    public double getSimTime() {
        return simTime;
    }

    public SimulationConfig getConfig() {
        return config;
    }

    public boolean isQueueMode() {
        return config.getMode() == SimulationConfig.Mode.QUEUE;
    }
}
