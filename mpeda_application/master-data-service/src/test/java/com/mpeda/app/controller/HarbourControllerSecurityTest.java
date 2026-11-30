package com.mpeda.app.controller;

import com.mpeda.app.config.SecurityConfig;
import com.mpeda.app.dto.response.HarbourResponse;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.security.JwtFilter;
import com.mpeda.app.service.HarbourService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = HarbourController.class)
@Import({SecurityConfig.class, JwtFilter.class})
class HarbourControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private HarbourService harbourService;

    @Test
    void listHarbours_withoutAuthentication_returnsOk() throws Exception {
        HarbourResponse harbour = HarbourResponse.builder()
                .id(UUID.randomUUID())
                .code("INCOK")
                .name("Cochin Fishing Harbour")
                .state("Kerala")
                .country("INDIA")
                .active(true)
                .build();

        PagedResponse<HarbourResponse> paged = PagedResponse.<HarbourResponse>builder()
                .content(List.of(harbour))
                .pageNumber(0)
                .pageSize(20)
                .totalElements(1)
                .totalPages(1)
                .isLast(true)
                .build();

        when(harbourService.listHarbours(isNull(), isNull(), isNull(), any(Pageable.class)))
                .thenReturn(paged);

        mockMvc.perform(get("/api/v1/harbours"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].code").value("INCOK"));
    }

    @Test
    void listHarbours_withFiltersAndInvalidBearerToken_stillReturnsOk() throws Exception {
        PagedResponse<HarbourResponse> paged = PagedResponse.<HarbourResponse>builder()
                .content(List.of())
                .pageNumber(0)
                .pageSize(10)
                .totalElements(0)
                .totalPages(0)
                .isLast(true)
                .build();

        when(harbourService.listHarbours(eq("kochi"), eq("Kerala"), eq(true), any(Pageable.class)))
                .thenReturn(paged);

        mockMvc.perform(get("/api/v1/harbours")
                        .header("Authorization", "Bearer invalid.jwt.token")
                        .param("search", "kochi")
                        .param("state", "Kerala")
                        .param("status", "true")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void getHarbourById_withoutAuthentication_returnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/harbours/{id}", UUID.randomUUID()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createHarbour_withoutAuthentication_returnsUnauthorized() throws Exception {
        mockMvc.perform(post("/api/v1/harbours")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"INCOK\",\"name\":\"Cochin Fishing Harbour\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "officer", roles = {"MPEDA_OFFICER"})
    void listHarbours_withAuthenticatedUser_returnsOk() throws Exception {
        PagedResponse<HarbourResponse> paged = PagedResponse.<HarbourResponse>builder()
                .content(List.of())
                .pageNumber(0)
                .pageSize(20)
                .totalElements(0)
                .totalPages(0)
                .isLast(true)
                .build();

        when(harbourService.listHarbours(isNull(), isNull(), isNull(), any(Pageable.class)))
                .thenReturn(paged);

        mockMvc.perform(get("/api/v1/harbours"))
                .andExpect(status().isOk());
    }
}
