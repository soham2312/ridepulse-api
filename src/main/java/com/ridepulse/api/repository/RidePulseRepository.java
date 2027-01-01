package com.ridepulse.api.repository;

import com.ridepulse.api.dto.ApiDtos.GoogleUserInfo;
import com.ridepulse.api.dto.ApiDtos.PreferenceCategoryDto;
import com.ridepulse.api.dto.ApiDtos.PreferenceOptionDto;
import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.dto.ApiDtos.RiderPreferenceDto;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

@Repository
public class RidePulseRepository {

    private final JdbcTemplate jdbcTemplate;

    public RidePulseRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public record UpsertRiderResult(RiderSummaryDto rider, boolean isNew) {}

    @Transactional
    public UpsertRiderResult findOrCreateByGoogleSub(GoogleUserInfo user) {
        Optional<RiderSummaryDto> existing = jdbcTemplate.query(
                """
                select id, username, display_name, avatar_url, bike_model, onboarding_completed
                from public.riders
                where google_sub = ?
                """,
                (rs, rowNum) -> new RiderSummaryDto(
                        rs.getObject("id", UUID.class),
                        rs.getString("username"),
                        rs.getString("display_name"),
                        rs.getString("avatar_url"),
                        rs.getString("bike_model"),
                        rs.getBoolean("onboarding_completed")
                ),
                user.sub()
        ).stream().findFirst();

        if (existing.isPresent()) {
            return new UpsertRiderResult(existing.get(), false);
        }

        UUID newId = UUID.randomUUID();
        String generatedUsername = "rider_" + newId.toString().substring(0, 8);
        jdbcTemplate.update(
                """
                insert into public.riders (id, google_sub, username, display_name, avatar_url, onboarding_completed)
                values (?, ?, ?, ?, ?, false)
                """,
                newId, user.sub(), generatedUsername, user.name(), user.picture()
        );

        return new UpsertRiderResult(
                new RiderSummaryDto(newId, generatedUsername, user.name(), user.picture(), null, false),
                true
        );
    }

    public Optional<RiderSummaryDto> findRiderById(UUID riderId) {
        return jdbcTemplate.query(
                """
                select id, username, display_name, avatar_url, bike_model, onboarding_completed
                from public.riders
                where id = ?
                """,
                (rs, rowNum) -> new RiderSummaryDto(
                        rs.getObject("id", UUID.class),
                        rs.getString("username"),
                        rs.getString("display_name"),
                        rs.getString("avatar_url"),
                        rs.getString("bike_model"),
                        rs.getBoolean("onboarding_completed")
                ),
                riderId
        ).stream().findFirst();
    }

    public boolean isUsernameTakenByOther(String username, UUID riderId) {
        Integer count = jdbcTemplate.queryForObject(
                "select count(*) from public.riders where lower(username) = lower(?) and id <> ?",
                Integer.class, username, riderId
        );
        return count != null && count > 0;
    }

    public RiderSummaryDto updateRider(UUID riderId, String username, String displayName, String bikeModel) {
        int updated = jdbcTemplate.update(
                """
                update public.riders
                set username = ?, display_name = ?, bike_model = ?, updated_at = now()
                where id = ?
                """,
                username, displayName, bikeModel, riderId
        );
        if (updated == 0) {
            throw new NoSuchElementException("Rider not found");
        }
        return findRiderById(riderId).orElseThrow(() -> new NoSuchElementException("Rider not found"));
    }

    public List<PreferenceCategoryDto> findPreferenceCatalog() {
        Map<UUID, PreferenceCategoryDto> categories = new LinkedHashMap<>();

        jdbcTemplate.query(
                """
                select id, code, name, description, sort_order
                from public.preference_categories
                where is_active = true
                order by sort_order, name
                """,
                rs -> {
                    UUID id = rs.getObject("id", UUID.class);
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
                    UUID catId = rs.getObject("category_id", UUID.class);
                    PreferenceCategoryDto cat = categories.get(catId);
                    if (cat != null) {
                        cat.options().add(new PreferenceOptionDto(
                                rs.getObject("id", UUID.class),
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

    public List<RiderPreferenceDto> findRiderPreferences(UUID riderId) {
        return jdbcTemplate.query(
                """
                select c.code as category_code,
                       c.name as category_name,
                       o.id   as option_id,
                       o.code as option_code,
                       o.name as option_name
                from public.rider_preferences rp
                join public.preference_options o on o.id = rp.option_id
                join public.preference_categories c on c.id = o.category_id
                where rp.rider_id = ?
                  and o.is_active = true
                  and c.is_active = true
                order by c.sort_order, o.sort_order, o.name
                """,
                (rs, rowNum) -> new RiderPreferenceDto(
                        rs.getString("category_code"),
                        rs.getString("category_name"),
                        rs.getObject("option_id", UUID.class),
                        rs.getString("option_code"),
                        rs.getString("option_name")
                ),
                riderId
        );
    }

    @Transactional
    public List<RiderPreferenceDto> replaceRiderPreferences(UUID riderId, List<UUID> optionIds) {
        List<UUID> uniqueIds = optionIds == null ? List.of() : optionIds.stream().distinct().toList();

        if (!uniqueIds.isEmpty()) {
            String placeholders = String.join(",", uniqueIds.stream().map(id -> "?").toList());
            Integer validCount = jdbcTemplate.queryForObject(
                    "select count(*) from public.preference_options where is_active = true and id in (" + placeholders + ")",
                    Integer.class,
                    uniqueIds.toArray()
            );
            if (validCount == null || validCount != uniqueIds.size()) {
                throw new IllegalArgumentException("One or more preference optionIds are invalid or inactive");
            }
        }

        jdbcTemplate.update("delete from public.rider_preferences where rider_id = ?", riderId);
        for (UUID optionId : uniqueIds) {
            jdbcTemplate.update(
                    "insert into public.rider_preferences (rider_id, option_id) values (?, ?)",
                    riderId, optionId
            );
        }

        if (!uniqueIds.isEmpty()) {
            jdbcTemplate.update(
                    "update public.riders set onboarding_completed = true, updated_at = now() where id = ?",
                    riderId
            );
        }

        return findRiderPreferences(riderId);
    }

    public record CreateOptionResult(PreferenceOptionDto option, boolean created) {}

    @Transactional
    public CreateOptionResult createOrGetOption(String categoryCode, String name, String description, UUID riderId) {
        UUID categoryId;
        try {
            categoryId = jdbcTemplate.queryForObject(
                    "select id from public.preference_categories where code = ? and is_active = true",
                    UUID.class, categoryCode
            );
        } catch (EmptyResultDataAccessException ex) {
            throw new NoSuchElementException("Preference category not found: " + categoryCode);
        }

        String code = slugify(name);
        if (code.isEmpty()) {
            throw new IllegalArgumentException("Option name must contain letters or numbers");
        }

        Optional<PreferenceOptionDto> existing = jdbcTemplate.query(
                """
                select id, code, name, description, source, sort_order
                from public.preference_options
                where category_id = ? and code = ?
                """,
                (rs, rowNum) -> new PreferenceOptionDto(
                        rs.getObject("id", UUID.class),
                        rs.getString("code"),
                        rs.getString("name"),
                        rs.getString("description"),
                        rs.getString("source"),
                        rs.getInt("sort_order")
                ),
                categoryId, code
        ).stream().findFirst();

        if (existing.isPresent()) {
            return new CreateOptionResult(existing.get(), false);
        }

        UUID newId = UUID.randomUUID();
        jdbcTemplate.update(
                """
                insert into public.preference_options (id, category_id, code, name, description, source, created_by_rider_id, sort_order)
                values (?, ?, ?, ?, ?, 'user', ?, 99)
                """,
                newId, categoryId, code, name.trim(), description, riderId
        );

        return new CreateOptionResult(
                new PreferenceOptionDto(newId, code, name.trim(), description, "user", 99),
                true
        );
    }

    public List<RideSummaryDto> findRides(String status, String optionCode) {
        String normalizedStatus = (status == null || status.isBlank()) ? "completed" : status.trim().toLowerCase(Locale.ROOT);
        List<Object> params = new ArrayList<>();
        StringBuilder sql = new StringBuilder("""
                select r.id, r.title, r.description, r.route_summary, r.ride_style,
                       r.distance_km, r.status, r.start_time
                from public.rides r
                where r.status = ?
                """);
        params.add(normalizedStatus);

        if (optionCode != null && !optionCode.isBlank()) {
            sql.append("""
                    and exists (
                        select 1
                        from public.ride_preference_tags rt
                        join public.preference_options po on po.id = rt.option_id
                        where rt.ride_id = r.id and po.code = ?
                    )
                    """);
            params.add(optionCode.trim().toLowerCase(Locale.ROOT));
        }

        sql.append(" order by r.start_time desc limit 50");

        List<RideSummaryDto> base = jdbcTemplate.query(
                sql.toString(),
                (rs, rowNum) -> new RideSummaryDto(
                        rs.getObject("id", UUID.class),
                        rs.getString("title"),
                        rs.getString("description"),
                        rs.getString("route_summary"),
                        rs.getString("ride_style"),
                        (Integer) rs.getObject("distance_km"),
                        rs.getString("status"),
                        rs.getTimestamp("start_time").toInstant().toString(),
                        new ArrayList<>()
                ),
                params.toArray()
        );

        if (base.isEmpty()) {
            return base;
        }

        Map<UUID, List<String>> tagMap = new LinkedHashMap<>();
        String placeholders = String.join(",", base.stream().map(r -> "?").toList());
        jdbcTemplate.query(
                """
                select rt.ride_id, po.code
                from public.ride_preference_tags rt
                join public.preference_options po on po.id = rt.option_id
                where rt.ride_id in (""" + placeholders + ") order by po.code",
                rs -> {
                    UUID rideId = rs.getObject("ride_id", UUID.class);
                    tagMap.computeIfAbsent(rideId, k -> new ArrayList<>()).add(rs.getString("code"));
                },
                base.stream().map(RideSummaryDto::id).toArray()
        );

        return base.stream()
                .map(r -> new RideSummaryDto(
                        r.id(), r.title(), r.description(), r.routeSummary(), r.rideStyle(),
                        r.distanceKm(), r.status(), r.startTime(), tagMap.getOrDefault(r.id(), List.of())
                ))
                .toList();
    }

    private String slugify(String input) {
        if (input == null) {
            return "";
        }
        return input.trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
    }
}
