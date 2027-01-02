package com.ridepulse.api.repository;

import com.ridepulse.api.dto.ApiDtos.PreferenceCategoryDto;
import com.ridepulse.api.dto.ApiDtos.PreferenceOptionDto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Pure SQL data-access layer for {@code public.preference_categories} and {@code public.preference_options}.
 * Contains zero business validation or transaction orchestration.
 */
@Repository
public class PreferenceRepository {

    private final JdbcTemplate jdbcTemplate;

    public PreferenceRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<PreferenceCategoryDto> findActiveCatalog() {
        Map<Long, PreferenceCategoryDto> categories = new LinkedHashMap<>();

        jdbcTemplate.query(
                """
                select id, code, name, description, sort_order
                from public.preference_categories
                where is_active = true
                order by sort_order, name
                """,
                rs -> {
                    Long id = rs.getLong("id");
                    categories.put(id, new PreferenceCategoryDto(
                            id,
                            rs.getString("code"),
                            rs.getString("name"),
                            rs.getString("description"),
                            rs.getInt("sort_order"),
                            new ArrayList<>()
                    ));
                }
        );

        jdbcTemplate.query(
                """
                select id, category_id, code, name, description, source, sort_order
                from public.preference_options
                where is_active = true
                order by sort_order, name
                """,
                rs -> {
                    Long catId = rs.getLong("category_id");
                    PreferenceCategoryDto cat = categories.get(catId);
                    if (cat != null) {
                        cat.options().add(new PreferenceOptionDto(
                                rs.getLong("id"),
                                rs.getString("code"),
                                rs.getString("name"),
                                rs.getString("description"),
                                rs.getString("source"),
                                rs.getInt("sort_order")
                        ));
                    }
                }
        );

        return new ArrayList<>(categories.values());
    }

    public int countActiveOptionsByIds(List<Long> uniqueIds) {
        if (uniqueIds == null || uniqueIds.isEmpty()) {
            return 0;
        }
        String placeholders = String.join(",", uniqueIds.stream().map(id -> "?").toList());
        Integer validCount = jdbcTemplate.queryForObject(
                "select count(*) from public.preference_options where is_active = true and id in (" + placeholders + ")",
                Integer.class,
                uniqueIds.toArray()
        );
        return validCount == null ? 0 : validCount;
    }

    public List<String> findActiveOptionCodesByIds(List<Long> uniqueIds) {
        if (uniqueIds == null || uniqueIds.isEmpty()) {
            return List.of();
        }
        String placeholders = String.join(",", uniqueIds.stream().map(id -> "?").toList());
        return jdbcTemplate.query(
                "select code from public.preference_options where is_active = true and id in (" + placeholders + ") order by code",
                (rs, rowNum) -> rs.getString("code"),
                uniqueIds.toArray()
        );
    }

    public Optional<Long> findActiveCategoryIdByCode(String categoryCode) {
        return jdbcTemplate.query(
                "select id from public.preference_categories where code = ? and is_active = true",
                (rs, rowNum) -> rs.getLong("id"),
                categoryCode
        ).stream().findFirst();
    }

    public Optional<PreferenceOptionDto> findOptionByCategoryIdAndCode(Long categoryId, String code) {
        return jdbcTemplate.query(
                """
                select id, code, name, description, source, sort_order
                from public.preference_options
                where category_id = ? and code = ?
                """,
                (rs, rowNum) -> new PreferenceOptionDto(
                        rs.getLong("id"),
                        rs.getString("code"),
                        rs.getString("name"),
                        rs.getString("description"),
                        rs.getString("source"),
                        rs.getInt("sort_order")
                ),
                categoryId,
                code
        ).stream().findFirst();
    }

    public Long insertUserOption(
            Long categoryId,
            String code,
            String name,
            String description,
            Long creatorRiderId
    ) {
        return jdbcTemplate.queryForObject(
                """
                insert into public.preference_options (
                    category_id, code, name, description, source, created_by_rider_id, sort_order
                )
                values (?, ?, ?, ?, 'user', ?, 99)
                returning id
                """,
                Long.class,
                categoryId,
                code,
                name,
                description,
                creatorRiderId
        );
    }
}
