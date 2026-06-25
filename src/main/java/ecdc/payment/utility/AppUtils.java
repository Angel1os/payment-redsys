package ecdc.payment.utility;

import ecdc.payment.enums.StatusCode;
import ecdc.payment.record.Response;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.time.ZonedDateTime;
import java.util.*;
import java.util.function.Function;

import static ecdc.payment.utility.AppConstants.*;

@Slf4j
public final class AppUtils {

    private static final SecureRandom RANDOM = new SecureRandom();

    private AppUtils() {
    }

    public static Response getResponse(String message, HttpStatus status, StatusCode code, Object data) {
        return Response.builder()
                .message(message)
                .httpStatus(status.value())
                .statusCode(code.value)
                .data(data)
                .dateTime(ZonedDateTime.now())
                .build();
    }

    public static Response getResponse(String message, HttpStatus status, StatusCode code) {
        return getResponse(message, status, code, null);
    }

    public static <E, D> Response buildPageResponse(Page<E> entityPage, Function<E, D> toDtoMapper) {
        Page<D> dtoPage = entityPage.map(toDtoMapper);
        return getResponse(FETCH_SUCCESS_MESSAGE, HttpStatus.OK, StatusCode.SUCCESS, dtoPage);
    }

    public static String extractViolationMessage(DataIntegrityViolationException ex) {
        String rootMsg = ex.getMostSpecificCause().getMessage();
        if (rootMsg.contains("unique constraint") || rootMsg.contains("uq_payment_order_number")) {
            return "A payment with this order number already exists";
        } else if (rootMsg.contains("foreign key")) {
            return "Related record not found";
        } else if (rootMsg.contains("not-null")) {
            return "Required field missing";
        }
        return "Invalid data provided";
    }

    public static Pageable getPageRequest(Map<String, String> params) {
        Map<String, String> safeParams = params != null ? new HashMap<>(params) : new HashMap<>();
        Sort sort = Sort.by(
                Sort.Direction.fromString(safeParams.getOrDefault(PARAM_SORT_DIR, DEFAULT_PAGE_SORT_DIR).trim()),
                safeParams.getOrDefault(PARAM_SORT_BY, DEFAULT_PAGE_SORT_BY).trim()
        );
        int pageNo = parseIntegerParam(safeParams.getOrDefault(PARAM_PAGE_NO, DEFAULT_PAGE_NUMBER));
        int pageSize = parseIntegerParam(safeParams.getOrDefault(PARAM_PAGE_SIZE, DEFAULT_PAGE_SIZE));
        return PageRequest.of(Math.max(pageNo - 1, 0), Math.max(pageSize, 1), sort);
    }

//    public static String generateOrderNumber() {
////        int value = RANDOM.nextInt(900_000_000) + 100_000_000;
////        return String.valueOf(value);
//        int randomNumber =
//    }

public static String generateOrderNumber() {
    int randomNumber = getRandomNumber(System.nanoTime());
    return new SimpleDateFormat("yyyyMMddHHmmssSSS").format(new Date()) + randomNumber;
}

    public static int getRandomNumber(long seed) {
        return getRandomNumberBase(seed);
    }

    public static int getRandomNumberBase(long seed) {
        Random rand = new Random(seed);
        return ((rand.nextInt(999999 - 100000 + rand.nextInt(999 - 100)) + 100) * 1000);
    }

    public static String toRedsysAmount(String amount) {
        var normalized = new java.math.BigDecimal(amount).movePointRight(2);
        return normalized.toBigInteger().toString();
    }

    public static HttpStatus mapRedsysResponseCode(String responseCode) {
        if (responseCode == null || responseCode.isBlank()) {
            return HttpStatus.BAD_GATEWAY;
        }
        return switch (responseCode) {
            case "0000", "0900" -> HttpStatus.OK;
            case "0101", "0102", "0104", "0116", "0180", "0184", "0190" -> HttpStatus.BAD_REQUEST;
            default -> HttpStatus.BAD_REQUEST;
        };
    }

    private static int parseIntegerParam(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 1;
        }
    }
}
