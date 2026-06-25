package ecdc.payment.enums;

public enum StatusCode {
    SUCCESS(0),
    CLIENT_ERROR(1),
    SERVER_ERROR(2);

    public final int value;

    StatusCode(int value) {
        this.value = value;
    }
}
