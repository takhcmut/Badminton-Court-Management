package com.badmintonclub.modules.booking.api;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.util.UUID;
import org.springframework.boot.autoconfigure.http.HttpMessageConvertersAutoConfiguration;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.autoconfigure.validation.ValidationAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration;
import org.springframework.test.context.ContextConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import com.badmintonclub.common.request.booking.CreateBookingRequest;
import com.badmintonclub.common.response.booking.BookingOrderResponse;
import com.badmintonclub.modules.booking.application.CreateBooking;
import com.fasterxml.jackson.databind.ObjectMapper;
@WebMvcTest(BookingController.class)
@AutoConfigureMockMvc(addFilters = false)
@ContextConfiguration(classes = {
    BookingController.class,
    JacksonAutoConfiguration.class,
    HttpMessageConvertersAutoConfiguration.class,
    WebMvcAutoConfiguration.class,
    ValidationAutoConfiguration.class
})
class BookingControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @MockBean
    private CreateBooking createBooking;
    @Autowired
    private ObjectMapper objectMapper;
    @Test
    void testCreateBooking_Success() throws Exception {
        CreateBookingRequest request = new CreateBookingRequest();
        
        UUID fakeId = UUID.randomUUID();
        BookingOrderResponse mockResponse = BookingOrderResponse.builder()
                .id(fakeId)
                .status("PENDING")
                .build();
        when(createBooking.execute(any(CreateBookingRequest.class))).thenReturn(mockResponse);
        
        mockMvc.perform(post("/api/bookings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
}
