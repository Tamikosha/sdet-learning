package kz.tamer.api.data;

import kz.tamer.api.models.Booking;
import kz.tamer.api.models.BookingDates;

import java.util.HashMap;
import java.util.Map;

public class TestData {

    private TestData() {

    }

    public static Booking validBooking() {
        return new Booking("Tamer", "Kokenov", 150, true,
                new BookingDates("2026-12-01", "2026-12-05"), "Breakfast");
    }

    public static Booking bookingWithName(String firstname, String lastname) {
        Booking booking = validBooking();
        booking.setFirstname(firstname);
        booking.setLastname(lastname);
        return booking;
    }
    public static Booking bookingWithDates(String checkin, String checkout) {
        Booking booking = validBooking();
        booking.setBookingdates(new BookingDates(checkin, checkout));
        return booking;
    }

    /** Тело брони в виде Map: для негативных тестов, где поле нужно удалить или подменить тип. */
    public static Map<String, Object> validBookingBody() {
        Map<String, Object> dates = new HashMap<>();
        dates.put("checkin", "2026-12-01");
        dates.put("checkout", "2026-12-05");

        Map<String, Object> body = new HashMap<>();
        body.put("firstname", "Tamer");
        body.put("lastname", "Kokenov");
        body.put("totalprice", 150);
        body.put("depositpaid", true);
        body.put("bookingdates", dates);
        body.put("additionalneeds", "Breakfast");
        return body;
    }

    /** Уникальное имя для общего стенда, чтобы поиск не находил чужие брони. */
    public static String uniqueName(String prefix) {
        return prefix + System.currentTimeMillis();
    }

}
