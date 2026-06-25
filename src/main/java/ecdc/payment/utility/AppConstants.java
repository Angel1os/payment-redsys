package ecdc.payment.utility;

public interface AppConstants {
    String PAYMENT_CONTEXT_PATH = "/api/v1/payments/";

    String SUCCESS_MESSAGE = "Request completed successfully!";
    String SAVED_MESSAGE = "Payment initiated successfully";
    String FETCH_SUCCESS_MESSAGE = "Records retrieved successfully!";
    String FETCH_SUCCESS_MESSAGE_BY_ID = "Record successfully retrieved by id";
    String NO_RECORD_FOUND = "No payment record found!";
    String UPDATED_MESSAGE = "Payment updated successfully";
    String NOTIFICATION_PROCESSED = "Redsys notification processed successfully";
    String SIMULATION_CONFIRMED = "Simulated payment confirmed successfully";

    String PARAM_PAGE_NO = "page";
    String PARAM_PAGE_SIZE = "size";
    String PARAM_SORT_BY = "sortBy";
    String PARAM_SORT_DIR = "sortDir";
    String DEFAULT_PAGE_SIZE = "25";
    String DEFAULT_PAGE_SORT_DIR = "desc";
    String DEFAULT_PAGE_SORT_BY = "createdAt";
    String DEFAULT_PAGE_NUMBER = "1";
}
