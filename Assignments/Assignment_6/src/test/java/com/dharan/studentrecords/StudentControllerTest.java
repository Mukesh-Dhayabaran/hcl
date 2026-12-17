package com.dharan.studentrecords;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class StudentControllerTest {

    private static final String NEW_STUDENT = "{\"rollNumber\":\"25IT021\",\"name\":\"Sanjay Raj\","
            + "\"email\":\"sanjay.raj@college.edu\",\"department\":\"IT\",\"yearOfStudy\":2,"
            + "\"cgpa\":8.35,\"dateOfBirth\":\"2007-06-18\"}";

    @Autowired
    private MockMvc mvc;

    @Test
    void listReturnsAllSeededStudents() throws Exception {
        mvc.perform(get("/api/v1/students"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5));
    }

    @Test
    void filtersByDepartmentAndYear() throws Exception {
        mvc.perform(get("/api/v1/students").param("department", "IT").param("year", "4"))
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void getMissingStudentReturns404ProblemDetail() throws Exception {
        mvc.perform(get("/api/v1/students/999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void createReturns201WithLocation() throws Exception {
        mvc.perform(post("/api/v1/students").contentType(MediaType.APPLICATION_JSON).content(NEW_STUDENT))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.rollNumber").value("25IT021"));
    }

    @Test
    void duplicateRollNumberReturns409() throws Exception {
        String body = NEW_STUDENT.replace("25IT021", "23IT001");
        mvc.perform(post("/api/v1/students").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidBodyReturns400WithFieldErrors() throws Exception {
        String body = "{\"rollNumber\":\"bad\",\"name\":\"\",\"email\":\"x\",\"department\":\"IT\","
                + "\"yearOfStudy\":5,\"cgpa\":11,\"dateOfBirth\":\"2999-01-01\"}";
        mvc.perform(post("/api/v1/students").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors.length()").value(6));
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        mvc.perform(post("/api/v1/students").contentType(MediaType.APPLICATION_JSON).content("{ not json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void putReplacesAllFields() throws Exception {
        String body = NEW_STUDENT.replace("Sanjay Raj", "Sanjay Raj K").replace("8.35", "8.90");
        mvc.perform(put("/api/v1/students/1").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Sanjay Raj K"))
                .andExpect(jsonPath("$.cgpa").value(8.90));
    }

    @Test
    void patchChangesOnlySentFields() throws Exception {
        mvc.perform(patch("/api/v1/students/1").contentType(MediaType.APPLICATION_JSON).content("{\"cgpa\":8.70}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cgpa").value(8.70))
                .andExpect(jsonPath("$.name").value("Arun Kumar"));
    }

    @Test
    void deleteReturns204ThenGetReturns404() throws Exception {
        mvc.perform(delete("/api/v1/students/5")).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/students/5")).andExpect(status().isNotFound());
    }
}
