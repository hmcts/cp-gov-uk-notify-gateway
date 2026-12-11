package uk.gov.hmcts.cp.notification.metrics;

import static java.util.Objects.requireNonNullElse;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

import uk.gov.hmcts.cp.notification.logging.CallOutcome;
import uk.gov.hmcts.cp.notification.logging.Channel;
import uk.gov.hmcts.cp.notification.logging.Dependency;
import uk.gov.hmcts.cp.notification.logging.FailureReason;
import uk.gov.hmcts.cp.notification.logging.NotificationOutcome;
import uk.gov.hmcts.cp.notification.logging.Operation;
import uk.gov.hmcts.cp.notification.logging.OutcomeReason;

import java.util.Optional;

/**
 * Counts the events the Azure Monitor log alerts count, so that the alerts can move to metrics. Each count is made
 * beside the structured log line it mirrors, and its tag values are the same enum values as that line's fields:
 * {@value #DEPENDENCY_CALLS} beside a call to another service (the provider-outage alert), and
 * {@value #NOTIFICATION_OUTCOMES} beside a rejected or failed notification (the requester-outcomes alert).
 *
 * <p>Tag values are bounded: enum values, and the reply queue, which is one per requesting context. A call with no
 * failure reason is tagged {@value #NO_REASON}. Status codes, notification ids and recipients are left out on
 * purpose.
 */
@Component
public class NotifyGatewayMetrics {
    public static final String DEPENDENCY_CALLS = "ng.dependency.calls";
    public static final String NOTIFICATION_OUTCOMES = "ng.notifications.outcome";

    public static final String DEPENDENCY_TAG = "dependency";
    public static final String OPERATION_TAG = "operation";
    public static final String CHANNEL_TAG = "channel";
    public static final String OUTCOME_TAG = "outcome";
    public static final String REASON_TAG = "reason";
    public static final String REPLY_QUEUE_TAG = "reply_queue";

    public static final String NO_REASON = "none";
    public static final String NO_REPLY_QUEUE = "none";

    private final MeterRegistry meterRegistry;

    public NotifyGatewayMetrics(final MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    /** A call to another service ended; {@code failureReason} says why when it failed without a status code. */
    public void recordDependencyCall(
            final Dependency dependency,
            final Operation operation,
            final Channel channel,
            final CallOutcome callOutcome,
            final Optional<FailureReason> failureReason) {
        final String reason = failureReason.map(FailureReason::getFieldValue).orElse(NO_REASON);
        Counter.builder(DEPENDENCY_CALLS)
                .description("Calls to GOV.UK Notify, Microsoft 365, Blob Storage and Material, by outcome")
                .tag(DEPENDENCY_TAG, dependency.getFieldValue())
                .tag(OPERATION_TAG, operation.getFieldValue())
                .tag(CHANNEL_TAG, channel.getFieldValue())
                .tag(OUTCOME_TAG, callOutcome.getFieldValue())
                .tag(REASON_TAG, reason)
                .register(meterRegistry)
                .increment();
    }

    /** A notification was rejected or failed, which the team that owns {@code replyQueue} is told about. */
    public void recordNotificationOutcome(
            final String replyQueue,
            final NotificationOutcome notificationOutcome,
            final OutcomeReason outcomeReason,
            final Channel channel) {
        Counter.builder(NOTIFICATION_OUTCOMES)
                .description("Notifications rejected or failed, by reply queue and reason")
                .tag(REPLY_QUEUE_TAG, requireNonNullElse(replyQueue, NO_REPLY_QUEUE))
                .tag(OUTCOME_TAG, notificationOutcome.getFieldValue())
                .tag(REASON_TAG, outcomeReason.getFieldValue())
                .tag(CHANNEL_TAG, channel.getFieldValue())
                .register(meterRegistry)
                .increment();
    }
}
