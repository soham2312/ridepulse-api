package com.ridepulse.api.repository;

import com.ridepulse.api.dto.ApiDtos.RiderPreferenceDto;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Pure SQL data-access layer for {@code public.riders} and {@code public.rider_preferences}.
 * Contains zero business validation or transaction orchestration.
 */
@Repository
public class RiderRepository {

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

    public RiderRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<RiderSummaryDto> findByGoogleSub(String googleSub) {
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

    public Optional<RiderSummaryDto> findById(Long riderId) {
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

    public boolean existsByUsernameIgnoreCase(String username) {
        Integer count = jdbcTemplate.queryForObject(
                "select count(*) from public.riders where lower(username) = lower(?)",
                Integer.class,
                username
        );
        return count != null && count > 0;
    }

    public boolean existsByUsernameIgnoreCaseAndIdNot(String username, Long excludeRiderId) {
        Integer count = jdbcTemplate.queryForObject(
                "select count(*) from public.riders where lower(username) = lower(?) and id <> ?",
                Integer.class,
                username,
                excludeRiderId
        );
        return count != null && count > 0;
    }

    public Long insertRider(
            String googleSub,
            String username,
            String displayName,
            String avatarUrl,
            String bikeModel,
            boolean onboardingCompleted
    ) {
        return jdbcTemplate.queryForObject(
                """
                insert into public.riders (
                    google_sub, username, display_name, avatar_url, bike_model, onboarding_completed
                )
                values (?, ?, ?, ?, ?, ?)
                returning id
                """,
                Long.class,
                googleSub,
                username,
                displayName,
                avatarUrl,
                bikeModel,
                onboardingCompleted
        );
    }

    public int updateRider(
            Long riderId,
            String username,
            String displayName,
            String avatarUrl,
            String bikeModel
    ) {
        return jdbcTemplate.update(
                """
                update public.riders
                set username = ?, display_name = ?, avatar_url = ?, bike_model = ?, updated_at = now()
                where id = ?
                """,
                username,
                displayName,
                avatarUrl,
                bikeModel,
                riderId
        );
    }

    public int updateRiderAndCompleteOnboarding(
            Long riderId,
            String username,
            String displayName,
            String avatarUrl,
            String bikeModel
    ) {
        return jdbcTemplate.update(
                """
                update public.riders
                set username = ?, display_name = ?, avatar_url = ?, bike_model = ?,
                    onboarding_completed = true, updated_at = now()
                where id = ?
                """,
                username,
                displayName,
                avatarUrl,
                bikeModel,
                riderId
        );
    }

    public int markOnboardingCompleted(Long riderId) {
        return jdbcTemplate.update(
                "update public.riders set onboarding_completed = true, updated_at = now() where id = ?",
                riderId
        );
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

    public void deleteRiderPreferences(Long riderId) {
        jdbcTemplate.update("delete from public.rider_preferences where rider_id = ?", riderId);
    }

    public void insertRiderPreferencesBatch(Long riderId, List<Long> optionIds) {
        if (optionIds == null || optionIds.isEmpty()) {
            return;
        }
        List<String> valueTuples = new ArrayList<>(optionIds.size());
        List<Object> params = new ArrayList<>(optionIds.size() * 2);
        for (Long optionId : optionIds) {
            valueTuples.add("(?, ?)");
            params.add(riderId);
            params.add(optionId);
        }
        String sql = "insert into public.rider_preferences (rider_id, option_id) values "
                + String.join(",", valueTuples)
                + " on conflict do nothing";
        jdbcTemplate.update(sql, params.toArray());
    }
}
