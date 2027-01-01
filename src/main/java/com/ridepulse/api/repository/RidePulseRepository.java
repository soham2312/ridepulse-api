package com.ridepulse.api.repository;

import com.ridepulse.api.dto.ApiDtos.PreferenceCategoryDto;
import com.ridepulse.api.dto.ApiDtos.PreferenceOptionDto;
import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.dto.ApiDtos.RiderPreferenceDto;
import com.ridepulse.api.dto.ApiDtos.RiderProfileResponse;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;

@Repository
public class RidePulseRepository {

    private static final RowMapper<RiderSummaryDto> RIDER_ROW_MAPPER = (rs, rowNum) -> {
        Timestamp createdTs = rs.getTimestamp("created_at");
        String createdIso = createdTs != null ? createdTs.toInstant().toString() : Instant.now().toString();
        return new RiderSummaryDto(
                rs.getLong("id"),
                rs.getString("username"),
                rs.getString("display_name"),
                rs.getString("avatar_url"),
                rs.getString("bike_model"),
                rs.getBoolean("onboarding_completed"),
                createdIso
        );
    };

    private final JdbcTemplate jdbcTemplate;

    public RidePulseRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<RiderSummaryDto> findRiderByGoogleSub(String googleSub) {
        return jdbcTemplate.query(
                """
                select id, username, display_name, avatar_url, bike_model, onboarding_completed, created_at
                from public.riders
                where google_sub = ?
                """,
                RIDER_ROW_MAPPER,
                googleSub
        ).stream().findFirst();
    }

    public Optional<RiderSummaryDto> findRiderById(Long riderId) {
        return jdbcTemplate.query(
                """
                select id, username, display_name, avatar_url, bike_model, onboarding_completed, created_at
                from public.riders
                where id = ?
                """,
                RIDER_ROW_MAPPER,
                riderId
        ).stream().findFirst();
    }

    public RiderProfileResponse getRiderProfile(Long riderId) {
        RiderSummaryDto rider = findRiderById(riderId)
                .orElseThrow(() -> new NoSuchElementException("Rider not found"));
        List<RiderPreferenceDto> prefs = findRiderPreferences(riderId);
        return toProfileResponse(rider, prefs);
    }

    public boolean isUsernameTaken(String username) {
        Integer count = jdbcTemplate.queryForObject(
                "select count(*) from public.riders where lower(username) = lower(?)",
                Integer.class,
                username
        );
        return count != null && count > 0;
    }

    public boolean isUsernameTakenByOther(String username, Long riderId) {
        Integer count = jdbcTemplate.queryForObject(
                "select count(*) from public.riders where lower(username) = lower(?) and id <> ?",
                Integer.class,
                username,
                riderId
        );
        return count != null && count > 0;
    }

    @Transactional
    public RiderProfileResponse createOrCompleteRiderAccount(
            String googleSub,
            String username,
            String displayName,
            String avatarUrl,
            String bikeModel,
            List<Long> optionIds
    ) {
        List<Long> uniqueIds = optionIds == null ? List.of() : optionIds.stream().distinct().toList();
        if (uniqueIds.isEmpty()) {
            throw new IllegalArgumentException("Please select at least one riding preference");
        }
        validateActiveOptionIds(uniqueIds);

        Optional<RiderSummaryDto> existing = findRiderByGoogleSub(googleSub);
        Long riderId;

        if (existing.isPresent()) {
            riderId = existing.get().id();
            if (isUsernameTakenByOther(username, riderId)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already taken");
            }
            jdbcTemplate.update(
                    """
                    update public.riders
                    set username = ?, display_name = ?, avatar_url = ?, bike_model = ?,
                        onboarding_completed = true, updated_at = now()
                    where id = ?
                    """,
                    username, displayName, avatarUrl, bikeModel, riderId
            );
        } else {
            if (isUsernameTaken(username)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already taken");
            }
            riderId = jdbcTemplate.queryForObject(
                    """
                    insert into public.riders (
                        google_sub, username, display_name, avatar_url, bike_model, onboarding_completed
                    )
                    values (?, ?, ?, ?, ?, true)
                    returning id
                    """,
                    Long.class,
                    googleSub, username, displayName, avatarUrl, bikeModel
            );
            if (riderId == null) {
                throw new IllegalStateException("Failed to generate rider ID");
            }
        }

        jdbcTemplate.update("delete from public.rider_preferences where rider_id = ?", riderId);
        for (Long optionId : uniqueIds) {
            jdbcTemplate.update(
                    "insert into public.rider_preferences (rider_id, option_id) values (?, ?)",
                    riderId, optionId
            );
        }

        return getRiderProfile(riderId);
    }

    public RiderSummaryDto updateRider(
            Long riderId,
            String username,
            String displayName,
            String avatarUrl,
            String bikeModel
    ) {
        int updated = jdbcTemplate.update(
                """
                update public.riders
                set username = ?, display_name = ?, avatar_url = ?, bike_model = ?, updated_at = now()
                where id = ?
                """,
                username, displayName, avatarUrl, bikeModel, riderId
        );
        if (updated == 0) {
            throw new NoSuchElementException("Rider not found");
        }
        return findRiderById(riderId).orElseThrow(() -> new NoSuchElementException("Rider not found"));
    }

    public List<PreferenceCategoryDto> findPreferenceCatalog() {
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

    public List<RiderPreferenceDto> findRiderPreferences(Long riderId) {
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
                        rs.getLong("option_id"),
                        rs.getString("option_code"),
                        rs.getString("option_name")
                ),
                riderId
        );
    }

    @Transactional
    public List<RiderPreferenceDto> replaceRiderPreferences(Long riderId, List<Long> optionIds) {
        List<Long> uniqueIds = optionIds == null ? List.of() : optionIds.stream().distinct().toList();
        validateActiveOptionIds(uniqueIds);

        jdbcTemplate.update("delete from public.rider_preferences where rider_id = ?", riderId);
        for (Long optionId : uniqueIds) {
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
    public CreateOptionResult createOrGetOption(String categoryCode, String name, String description, Long riderId) {
        Long categoryId;
        try {
            categoryId = jdbcTemplate.queryForObject(
                    "select id from public.preference_categories where code = ? and is_active = true",
                    Long.class, categoryCode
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
                        rs.getLong("id"),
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

        Long newId = jdbcTemplate.queryForObject(
                """
                insert into public.preference_options (category_id, code, name, description, source, created_by_rider_id, sort_order)
                values (?, ?, ?, ?, 'user', ?, 99)
                returning id
                """,
                Long.class,
                categoryId, code, name.trim(), description, riderId
        );
        if (newId == null) {
            throw new IllegalStateException("Failed to generate preference option ID");
        }

        return new CreateOptionResult(
                new PreferenceOptionDto(newId, code, name.trim(), description, "user", 99),
                true
        );
    }

    public List<RideSummaryDto> findRides(String status, String optionCode) {
        String normalizedStatus = (status == null || status.isBlank())
                ? "all"
                : status.trim().toLowerCase(Locale.ROOT);

        List<Object> params = new ArrayList<>();
        StringBuilder sql = new StringBuilder("""
                select r.id, r.title, r.description, r.route_summary, r.ride_style,
                       r.distance_km, r.status, r.start_time
                from public.rides r
                """);

        if ("all".equals(normalizedStatus)) {
            sql.append(" where r.status in ('active', 'planned', 'completed') ");
        } else {
            sql.append(" where r.status = ? ");
            params.add(normalizedStatus);
        }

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

        sql.append("""
                order by
                  case r.status
                    when 'active' then 1
                    when 'planned' then 2
                    else 3
                  end,
                  case when r.status = 'planned' then r.start_time end asc,
                  r.start_time desc
                limit 100
                """);

        List<RideSummaryDto> base = jdbcTemplate.query(
                sql.toString(),
                (rs, rowNum) -> new RideSummaryDto(
                        rs.getLong("id"),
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

        Map<Long, List<String>> tagMap = new LinkedHashMap<>();
        String placeholders = String.join(",", base.stream().map(r -> "?").toList());
        jdbcTemplate.query(
                """
                select rt.ride_id, po.code
                from public.ride_preference_tags rt
                join public.preference_options po on po.id = rt.option_id
                where rt.ride_id in (""" + placeholders + ") order by po.code",
                rs -> {
                    Long rideId = rs.getLong("ride_id");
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

    public static RiderProfileResponse toProfileResponse(RiderSummaryDto rider, List<RiderPreferenceDto> prefs) {
        return new RiderProfileResponse(
                rider.id(),
                rider.username(),
                rider.displayName(),
                rider.avatarUrl(),
                rider.bikeModel(),
                rider.onboardingCompleted(),
                rider.createdAt(),
                prefs
        );
    }

    private void validateActiveOptionIds(List<Long> uniqueIds) {
        if (uniqueIds.isEmpty()) {
            return;
        }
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
