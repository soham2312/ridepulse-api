package com.ridepulse.api.controller;

import com.ridepulse.api.dto.ApiDtos.PreferenceCategoryDto;
import com.ridepulse.api.dto.ApiDtos.PreferenceOptionDto;
import com.ridepulse.api.pipeline.core.RecordingTransactionManager;
import com.ridepulse.api.pipeline.core.TransactionalWritePipeline;
import com.ridepulse.api.pipeline.core.ValidatorFactory;
import com.ridepulse.api.pipeline.preference.AddPreferenceOptionPipelineConfig;
import com.ridepulse.api.repository.PreferenceRepository;
import com.ridepulse.api.security.AuthResolver;
import com.ridepulse.api.service.PreferenceService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PreferenceController.class)
@Import({
        PreferenceService.class,
        TransactionalWritePipeline.class,
        ValidatorFactory.class,
        AddPreferenceOptionPipelineConfig.class,
        RecordingTransactionManager.class
})
class PreferenceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PreferenceRepository preferenceRepository;

    @MockitoBean
    private AuthResolver authResolver;

    @Test
    void getCatalogReturnsTwoLevelCategoriesAndOptionsWithNumericIds() throws Exception {
        when(preferenceRepository.findActiveCatalog()).thenReturn(List.of(
                new PreferenceCategoryDto(
                        1L,
                        "terrain",
                        "Terrain & Road Type",
                        "Roads you enjoy",
                        1,
                        List.of(new PreferenceOptionDto(101L, "ghats", "Ghats & Hairpins", "Twisty climbs", "system", 2))
                )
        ));

        mockMvc.perform(get("/api/preferences"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categories[0].id").value(1))
                .andExpect(jsonPath("$.categories[0].code").value("terrain"))
                .andExpect(jsonPath("$.categories[0].options[0].id").value(101))
                .andExpect(jsonPath("$.categories[0].options[0].code").value("ghats"));
    }
}
