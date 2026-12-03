package com.atharv.ems;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class EmployeeApiTest {

    @Autowired
    private MockMvc mvc;

    @Test
    @WithMockUser(roles = "ADMIN")
    void listReturnsSeededEmployees() throws Exception {
        mvc.perform(get("/api/employees"))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThan(0)));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createRejectsInvalidEmail() throws Exception {
        String json = """
            {"firstName":"A","lastName":"B","email":"nope","department":"Sales",
             "jobTitle":"Rep","salary":1000,"joinDate":"2024-01-01"}
            """;
        mvc.perform(post("/api/employees").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json))
           .andExpect(status().isBadRequest());
    }
}
