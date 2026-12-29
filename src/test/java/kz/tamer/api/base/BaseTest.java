package kz.tamer.api.base;

import io.qameta.allure.Step;
import io.restassured.response.Response;
import kz.tamer.api.clients.BookingApi;
import kz.tamer.api.models.Booking;
import org.junit.jupiter.api.AfterEach;

import java.util.ArrayList;
import java.util.List;

public abstract class BaseTest {

    protected final BookingApi bookingApi = new BookingApi();

    private final List<Integer> createdBookingIds = new ArrayList<>();
    private String token;

    protected String token() {
        if (token == null) {
            token = bookingApi.token();
        }
        return token;
    }

    protected int createBooking(Booking booking) {
        int id = bookingApi.createBooking(booking);
        createdBookingIds.add(id);
        return id;
    }

    protected void markDeleted(int id) {
        createdBookingIds.remove(Integer.valueOf(id));
    }

    @AfterEach
    @Step("Удалить тестовые данные")
    void cleanUp() {
        for (int id : new ArrayList<>(createdBookingIds)) {
            try {
                bookingApi.deleteBooking(id, token());
            } catch (AssertionError | RuntimeException e) {

            }
            createdBookingIds.clear();

        }
    }

    protected void trackIfCreated(Response response) {
        String contentType = response.getContentType();
        if (contentType == null || !contentType.contains("application/json")) {
            return;
        }
        Integer id = response.path("bookingid");
        if (id != null) {
            createdBookingIds.add(id);
        }
    }
}
