package uk.gov.hmcts.cp.notification.metrics;

import static java.util.Optional.empty;
import static java.util.Optional.of;
import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.cp.notification.logging.CallOutcome.SUCCEEDED;
import static uk.gov.hmcts.cp.notification.logging.CallOutcome.TRANSIENT_FAILURE;
import static uk.gov.hmcts.cp.notification.logging.Channel.EMAIL;
import static uk.gov.hmcts.cp.notification.logging.Channel.LETTER;
import static uk.gov.hmcts.cp.notification.logging.Dependency.GOV_UK_NOTIFY;
import static uk.gov.hmcts.cp.notification.logging.Dependency.MICROSOFT_365;
import static uk.gov.hmcts.cp.notification.logging.FailureReason.NO_RESPONSE;
import static uk.gov.hmcts.cp.notification.logging.NotificationOutcome.FAILED;
import static uk.gov.hmcts.cp.notification.logging.NotificationOutcome.REJECTED;
import static uk.gov.hmcts.cp.notification.logging.Operation.SEND;
import static uk.gov.hmcts.cp.notification.logging.Operation.STATUS_CHECK;
import static uk.gov.hmcts.cp.notification.logging.OutcomeReason.INVALID_REQUEST;
import static uk.gov.hmcts.cp.notification.logging.OutcomeReason.PROVIDER_NO_RESPONSE;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.util.Collection;

class NotifyGatewayMetricsTest {
    private final SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();
    private final NotifyGatewayMetrics notifyGatewayMetrics = new NotifyGatewayMetrics(meterRegistry);

    @Test
    void should_count_a_failed_call_with_the_same_values_as_its_log_fields() {
        notifyGatewayMetrics.recordDependencyCall(GOV_UK_NOTIFY, SEND, LETTER, TRANSIENT_FAILURE, of(NO_RESPONSE));

        final Counter counter = meterRegistry.get("ng.dependency.calls")
                .tag("dependency", "gov-uk-notify")
                .tag("operation", "send")
                .tag("channel", "letter")
                .tag("outcome", "transient-failure")
                .tag("reason", "no-response")
                .counter();
        assertThat(counter.count()).isEqualTo(1.0);
    }

    @Test
    void should_tag_a_call_without_a_failure_reason_with_none() {
        notifyGatewayMetrics.recordDependencyCall(MICROSOFT_365, SEND, EMAIL, SUCCEEDED, empty());

        final Counter counter = meterRegistry.get("ng.dependency.calls").tag("reason", "none").counter();
        assertThat(counter.count()).isEqualTo(1.0);
    }

    @Test
    void should_keep_one_series_per_combination_of_tag_values() {
        notifyGatewayMetrics.recordDependencyCall(GOV_UK_NOTIFY, STATUS_CHECK, EMAIL, SUCCEEDED, empty());
        notifyGatewayMetrics.recordDependencyCall(GOV_UK_NOTIFY, STATUS_CHECK, EMAIL, SUCCEEDED, empty());
        notifyGatewayMetrics.recordDependencyCall(GOV_UK_NOTIFY, SEND, EMAIL, SUCCEEDED, empty());

        final Collection<Meter> meters = meterRegistry.get("ng.dependency.calls").meters();
        assertThat(meters).hasSize(2);
        final Counter statusChecks = meterRegistry.get("ng.dependency.calls").tag("operation", "status-check").counter();
        assertThat(statusChecks.count()).isEqualTo(2.0);
    }

    @Test
    void should_count_a_failed_notification_by_reply_queue_reason_and_channel() {
        notifyGatewayMetrics.recordNotificationOutcome("stagingdvla.reply", FAILED, PROVIDER_NO_RESPONSE, EMAIL);

        final Counter counter = meterRegistry.get("ng.notifications.outcome")
                .tag("reply_queue", "stagingdvla.reply")
                .tag("outcome", "failed")
                .tag("reason", "provider-no-response")
                .tag("channel", "email")
                .counter();
        assertThat(counter.count()).isEqualTo(1.0);
    }

    @Test
    void should_count_a_rejected_request_that_named_no_reply_queue_under_none() {
        notifyGatewayMetrics.recordNotificationOutcome(null, REJECTED, INVALID_REQUEST, LETTER);

        final Counter counter = meterRegistry.get("ng.notifications.outcome")
                .tag("reply_queue", "none")
                .tag("outcome", "rejected")
                .counter();
        assertThat(counter.count()).isEqualTo(1.0);
    }
}
