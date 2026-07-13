package pp;

public enum EventType {
    TRANSFER_INITIATED("transfer.initiated"),
    FUNDS_RESERVED("funds.reserved"),
    FUNDS_RESERVATION_FAILED("funds.reservation.failed"),
    CREDIT_REQUESTED("credit.requested"),
    FUNDS_CREDITED("funds.credited"),
    CREDIT_FAILED("credit.failed"),
    FUNDS_RELEASE_REQUESTED("funds.release.requested"),
    FUNDS_RELEASED("funds.released"),
    TRANSFER_COMPLETED("transfer.completed"),
    TRANSFER_FAILED("transfer.failed");

    private final String topicName;

    EventType(String topicName) {
        this.topicName = topicName;
    }

    public String getTopicName() {
        return topicName;
    }
}
