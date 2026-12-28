package io.github.piotrkaczmarski.tradearena.trading.api;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
public class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void validOrderReturns201WithTheLocationOfTheNewOrder() throws Exception {
        // language=JSON
        String testRequestSerialized = """
            {
                "player":"player-id",
                "instrument":"GAMS",
                "side":"BUY",
                "price":100.01,
                "quantity":100
            }
            """;

        MockHttpServletResponse response = mockMvc.perform(post("/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(testRequestSerialized))
            .andExpect(status().isCreated())
            .andExpect(header().exists("Location"))
            .andReturn()
            .getResponse();

        String id = JsonPath.read(response.getContentAsString(), "$.id");
        assertThat(id).isNotBlank();
        assertThat(response.getHeader("Location")).endsWith("/orders/" + id);

        String orderStatus = JsonPath.read(response.getContentAsString(), "$.status");
        assertEquals("ACCEPTED", orderStatus);
    }

    @Test
    void wrongFieldReturns400NamingTheField() throws Exception {
        // language=JSON
        String testRequestSerialized = """
            {
                "player":"player-id",
                "instrument":"GAMS",
                "side":"BUY",
                "price":100.01,
                "quantity": 0
            }
            """;

        mockMvc.perform(post("/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(testRequestSerialized))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.errors.length()").value(1))
            .andExpect(jsonPath("$.errors[0].field").value("quantity"));
    }

    @Test
    void malformedJsonReturns400WithoutFieldErrors() throws Exception {
        String testRequestSerialized = """
            {
                "player":"player-id",
                "instrument":"GAMS",
                "side":"BUY",
                "price":
            """;

        mockMvc.perform(post("/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(testRequestSerialized))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.errors").doesNotExist());
    }
}
