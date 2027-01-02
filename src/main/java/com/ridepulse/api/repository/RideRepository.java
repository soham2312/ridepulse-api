package com.ridepulse.api.repository;

import com.ridepulse.api.dto.ApiDtos.RideParticipantDto;
import com.ridepulse.api.dto.ApiDtos.RideStopDto;
import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Pure fine-grained SQL data-access layer for {@code public.rides}, {@code public.ride_participants},
 * {@code public.ride_preference_tags}, and {@code public.ride_stops}.
 * Contains strictly database calls and row mappers — zero business validation or transaction logic.
 */
@Repository
public class RideRepository {

    public record PreparedStopRow(
            String name,
            String stopType,
            double lat,
            double lng,
            int orderIndex,
            Timestamp arrivalTs,
            String arrivalIso
    ) {}

    public record ExistingRideRow(
            Long id,
            Long creatorId,
            String hostUsername,
            String hostDisplayName,
            String hostAvatarUrl,
            String title,
            String description,
            String routeSummary,
            String rideStyle,
            Integer distanceKm,
            Integer maxRiders,
            int participantCount,
            String status,
            Instant startTime,
            double startLat,
            double startLng,
            double endLat,
            double endLng,
            String hostPhone
    ) {}

    private final JdbcTemplate jdbcTemplate;

    public RideRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<RideSummaryDto> findRides(
            String normalizedStatus,
            String normalizedOptionCode,
            Long viewerRiderId
    ) {
        return findRides(normalizedStatus, normalizedOptionCode, viewerRiderId, false, null);
    }

    public List<RideSummaryDto> findRides(
            String normalizedStatus,
            String normalizedOptionCode,
            Long viewerRiderId,
            boolean friendsOnly,
            String normalizedSort
    ) {
        long safeViewerId = viewerRiderId == null ? -1L : viewerRiderId;
        boolean recommendedSort = "recommended".equals(normalizedSort);

        List<Object> params = new ArrayList<>();
        // caller_friends CTE params (3) + caller_prefs CTE param (1) + joined_by_me param (1)
        params.add(safeViewerId);
        params.add(safeViewerId);
        params.add(safeViewerId);
        params.add(safeViewerId);
        params.add(safeViewerId);

        StringBuilder sql = new StringBuilder("""
                with caller_friends as (
                    select case when rf.low_rider_id = ? then rf.high_rider_id else rf.low_rider_id end as friend_id
                    from public.rider_friendships rf
                    where rf.status = 'ACCEPTED'
                      and (rf.low_rider_id = ? or rf.high_rider_id = ?)
                ),
                caller_prefs as (
                    select rpref.option_id
                    from public.rider_preferences rpref
                    where rpref.rider_id = ?
                )
                select r.id,
                       r.creator_id,
                       host.username as host_username,
                       host.avatar_url as host_avatar_url,
                       r.title,
                       r.description,
                       r.route_summary,
                       r.ride_style,
                       r.distance_km,
                       r.max_riders,
                       (select count(*) from public.ride_participants rp
                        where rp.ride_id = r.id and rp.status = 'joined') as participant_count,
                       (select count(*) from public.ride_stops rs
                        where rs.ride_id = r.id) as stop_count,
                       exists (
                           select 1 from public.ride_participants rp
                           where rp.ride_id = r.id and rp.rider_id = ? and rp.status = 'joined'
                       ) as joined_by_me,
                       exists (
                           select 1 from caller_friends cf where cf.friend_id = r.creator_id
                       ) as hosted_by_friend,
                       (select count(*)
                        from public.ride_participants rp
                        join caller_friends cf on cf.friend_id = rp.rider_id
                        where rp.ride_id = r.id
                          and rp.status = 'joined'
                          and rp.rider_id <> r.creator_id) as joined_friend_count,
                       coalesce((
                           select string_agg(sub.username, ',' order by sub.joined_at desc)
                           from (
                               select rd.username, rp.joined_at
                               from public.ride_participants rp
                               join caller_friends cf on cf.friend_id = rp.rider_id
                               join public.riders rd on rd.id = rp.rider_id
                               where rp.ride_id = r.id
                                 and rp.status = 'joined'
                                 and rp.rider_id <> r.creator_id
                               order by rp.joined_at desc
                               limit 3
                           ) sub
                       ), '') as joined_friend_usernames_csv,
                       (select count(*)
                        from public.ride_preference_tags rpt
                        join caller_prefs cp on cp.option_id = rpt.option_id
                        where rpt.ride_id = r.id) as dna_overlap_count,
                       r.status,
                       r.start_time
                from public.rides r
                join public.riders host on host.id = r.creator_id
                """);

        if ("all".equals(normalizedStatus)) {
            sql.append(" where r.status in ('active', 'planned', 'completed') ");
        } else {
            sql.append(" where r.status = ? ");
            params.add(normalizedStatus);
        }

        if (normalizedOptionCode != null && !normalizedOptionCode.isEmpty()) {
            sql.append("""
                    and exists (
                        select 1
                        from public.ride_preference_tags rt
                        join public.preference_options po on po.id = rt.option_id
                        where rt.ride_id = r.id and po.code = ?
                    )
                    """);
            params.add(normalizedOptionCode);
        }

        if (friendsOnly) {
            sql.append("""
                    and (
                        exists (select 1 from caller_friends cf where cf.friend_id = r.creator_id)
                        or exists (
                            select 1
                            from public.ride_participants rp
                            join caller_friends cf on cf.friend_id = rp.rider_id
                            where rp.ride_id = r.id and rp.status = 'joined'
                        )
                    )
                    """);
        }

        if (recommendedSort) {
            sql.append("""
                    order by
                      case r.status
                        when 'active' then 1
                        when 'planned' then 2
                        else 3
                      end,
                      ((case when exists (select 1 from caller_friends cf where cf.friend_id = r.creator_id) then 50 else 0 end)
                       + ((select count(*)
                           from public.ride_participants rp
                           join caller_friends cf on cf.friend_id = rp.rider_id
                           where rp.ride_id = r.id
                             and rp.status = 'joined'
                             and rp.rider_id <> r.creator_id) * 25)
                       + ((select count(*)
                           from public.ride_preference_tags rpt
                           join caller_prefs cp on cp.option_id = rpt.option_id
                           where rpt.ride_id = r.id) * 10)) desc,
                      case when r.status = 'planned' then r.start_time end asc,
                      r.start_time desc
                    limit 100
                    """);
        } else {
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
        }

        List<RideSummaryDto> base = jdbcTemplate.query(
                sql.toString(),
                (rs, rowNum) -> mapRideSummary(rs),
                params.toArray()
        );
        return attachTagsToRides(base);
    }

    public List<RideSummaryDto> findRidesForRider(Long targetRiderId, Long viewerRiderId) {
        long safeViewerId = viewerRiderId == null ? -1L : viewerRiderId;
        List<RideSummaryDto> base = jdbcTemplate.query(
                """
                with caller_friends as (
                    select case when rf.low_rider_id = ? then rf.high_rider_id else rf.low_rider_id end as friend_id
                    from public.rider_friendships rf
                    where rf.status = 'ACCEPTED'
                      and (rf.low_rider_id = ? or rf.high_rider_id = ?)
                )
                select r.id,
                       r.creator_id,
                       host.username as host_username,
                       host.avatar_url as host_avatar_url,
                       r.title,
                       r.description,
                       r.route_summary,
                       r.ride_style,
                       r.distance_km,
                       r.max_riders,
                       (select count(*) from public.ride_participants rp
                        where rp.ride_id = r.id and rp.status = 'joined') as participant_count,
                       (select count(*) from public.ride_stops rs
                        where rs.ride_id = r.id) as stop_count,
                       exists (
                           select 1 from public.ride_participants rp
                           where rp.ride_id = r.id and rp.rider_id = ? and rp.status = 'joined'
                       ) as joined_by_me,
                       exists (
                           select 1 from caller_friends cf where cf.friend_id = r.creator_id
                       ) as hosted_by_friend,
                       (select count(*)
                        from public.ride_participants rp
                        join caller_friends cf on cf.friend_id = rp.rider_id
                        where rp.ride_id = r.id
                          and rp.status = 'joined'
                          and rp.rider_id <> r.creator_id) as joined_friend_count,
                       coalesce((
                           select string_agg(sub.username, ',' order by sub.joined_at desc)
                           from (
                               select rd.username, rp.joined_at
                               from public.ride_participants rp
                               join caller_friends cf on cf.friend_id = rp.rider_id
                               join public.riders rd on rd.id = rp.rider_id
                               where rp.ride_id = r.id
                                 and rp.status = 'joined'
                                 and rp.rider_id <> r.creator_id
                               order by rp.joined_at desc
                               limit 3
                           ) sub
                       ), '') as joined_friend_usernames_csv,
                       r.status,
                       r.start_time
                from public.rides r
                join public.riders host on host.id = r.creator_id
                where r.status in ('active', 'planned', 'completed')
                  and (
                      r.creator_id = ?
                      or exists (
                          select 1 from public.ride_participants rp
                          where rp.ride_id = r.id and rp.rider_id = ? and rp.status = 'joined'
                      )
                  )
                order by
                  case r.status
                    when 'active' then 1
                    when 'planned' then 2
                    else 3
                  end,
                  case when r.status = 'planned' then r.start_time end asc,
                  r.start_time desc
                limit 100
                """,
                (rs, rowNum) -> mapRideSummary(rs),
                safeViewerId,
                safeViewerId,
                safeViewerId,
                safeViewerId,
                targetRiderId,
                targetRiderId
        );
        return attachTagsToRides(base);
    }

    public Optional<RideSummaryDto> findRideSummaryById(Long rideId, Long viewerRiderId) {
        long safeViewerId = viewerRiderId == null ? -1L : viewerRiderId;
        List<RideSummaryDto> found = jdbcTemplate.query(
                """
                with caller_friends as (
                    select case when rf.low_rider_id = ? then rf.high_rider_id else rf.low_rider_id end as friend_id
                    from public.rider_friendships rf
                    where rf.status = 'ACCEPTED'
                      and (rf.low_rider_id = ? or rf.high_rider_id = ?)
                )
                select r.id,
                       r.creator_id,
                       host.username as host_username,
                       host.avatar_url as host_avatar_url,
                       r.title,
                       r.description,
                       r.route_summary,
                       r.ride_style,
                       r.distance_km,
                       r.max_riders,
                       (select count(*) from public.ride_participants rp
                        where rp.ride_id = r.id and rp.status = 'joined') as participant_count,
                       (select count(*) from public.ride_stops rs
                        where rs.ride_id = r.id) as stop_count,
                       exists (
                           select 1 from public.ride_participants rp
                           where rp.ride_id = r.id and rp.rider_id = ? and rp.status = 'joined'
                       ) as joined_by_me,
                       exists (
                           select 1 from caller_friends cf where cf.friend_id = r.creator_id
                       ) as hosted_by_friend,
                       (select count(*)
                        from public.ride_participants rp
                        join caller_friends cf on cf.friend_id = rp.rider_id
                        where rp.ride_id = r.id
                          and rp.status = 'joined'
                          and rp.rider_id <> r.creator_id) as joined_friend_count,
                       coalesce((
                           select string_agg(sub.username, ',' order by sub.joined_at desc)
                           from (
                               select rd.username, rp.joined_at
                               from public.ride_participants rp
                               join caller_friends cf on cf.friend_id = rp.rider_id
                               join public.riders rd on rd.id = rp.rider_id
                               where rp.ride_id = r.id
                                 and rp.status = 'joined'
                                 and rp.rider_id <> r.creator_id
                               order by rp.joined_at desc
                               limit 3
                           ) sub
                       ), '') as joined_friend_usernames_csv,
                       r.status,
                       r.start_time
                from public.rides r
                join public.riders host on host.id = r.creator_id
                where r.id = ?
                """,
                (rs, rowNum) -> mapRideSummary(rs),
                safeViewerId,
                safeViewerId,
                safeViewerId,
                safeViewerId,
                rideId
        );
        if (found.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(attachTagsToRides(found).get(0));
    }

    public Optional<ExistingRideRow> findRideForUpdate(Long rideId) {
        List<ExistingRideRow> rows = jdbcTemplate.query(
                """
                select r.id,
                       r.creator_id,
                       host.username as host_username,
                       host.display_name as host_display_name,
                       host.avatar_url as host_avatar_url,
                       r.title,
                       r.description,
                       r.route_summary,
                       r.ride_style,
                       r.distance_km,
                       r.max_riders,
                       (select count(*) from public.ride_participants rp
                        where rp.ride_id = r.id and rp.status = 'joined') as participant_count,
                       r.status,
                       r.start_time,
                       r.start_lat,
                       r.start_lng,
                       r.end_lat,
                       r.end_lng,
                       r.host_phone
                from public.rides r
                join public.riders host on host.id = r.creator_id
                where r.id = ?
                for update of r
                """,
                (rs, rowNum) -> new ExistingRideRow(
                        rs.getLong("id"),
                        rs.getLong("creator_id"),
                        rs.getString("host_username"),
                        rs.getString("host_display_name"),
                        rs.getString("host_avatar_url"),
                        rs.getString("title"),
                        rs.getString("description"),
                        rs.getString("route_summary"),
                        rs.getString("ride_style"),
                        (Integer) rs.getObject("distance_km"),
                        (Integer) rs.getObject("max_riders"),
                        rs.getInt("participant_count"),
                        rs.getString("status"),
                        rs.getTimestamp("start_time").toInstant(),
                        rs.getDouble("start_lat"),
                        rs.getDouble("start_lng"),
                        rs.getDouble("end_lat"),
                        rs.getDouble("end_lng"),
                        rs.getString("host_phone")
                ),
                rideId
        );
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    public String findVisibleHostPhone(Long rideId, Long viewerRiderId) {
        if (viewerRiderId == null) {
            return null;
        }
        List<String> rows = jdbcTemplate.query(
                """
                select r.host_phone
                from public.rides r
                where r.id = ?
                  and (
                      r.creator_id = ?
                      or exists (
                          select 1 from public.ride_participants rp
                          where rp.ride_id = r.id
                            and rp.rider_id = ?
                            and rp.status = 'joined'
                      )
                  )
                """,
                (rs, rowNum) -> rs.getString("host_phone"),
                rideId,
                viewerRiderId,
                viewerRiderId
        );
        return rows.isEmpty() ? null : rows.get(0);
    }

    public List<RideParticipantDto> findRideParticipants(Long rideId) {
        return jdbcTemplate.query(
                """
                select rd.id as rider_id,
                       rd.username,
                       rd.display_name,
                       rd.avatar_url,
                       rd.bike_model,
                       rp.role,
                       rp.joined_at
                from public.ride_participants rp
                join public.riders rd on rd.id = rp.rider_id
                where rp.ride_id = ? and rp.status = 'joined'
                order by case rp.role when 'host' then 0 else 1 end, rp.joined_at asc
                """,
                (rs, rowNum) -> new RideParticipantDto(
                        rs.getLong("rider_id"),
                        rs.getString("username"),
                        rs.getString("display_name"),
                        rs.getString("avatar_url"),
                        rs.getString("bike_model"),
                        rs.getString("role"),
                        rs.getTimestamp("joined_at").toInstant().toString()
                ),
                rideId
        );
    }

    public List<RideStopDto> findRideStops(Long rideId) {
        return jdbcTemplate.query(
                """
                select id, name, stop_type, lat, lng, order_index, planned_arrival
                from public.ride_stops
                where ride_id = ?
                order by order_index asc, id asc
                """,
                (rs, rowNum) -> {
                    Timestamp arrival = rs.getTimestamp("planned_arrival");
                    return new RideStopDto(
                            rs.getLong("id"),
                            rs.getString("name"),
                            rs.getString("stop_type"),
                            rs.getDouble("lat"),
                            rs.getDouble("lng"),
                            rs.getInt("order_index"),
                            arrival != null ? arrival.toInstant().toString() : null
                    );
                },
                rideId
        );
    }

    public Long insertRide(
            Long creatorId,
            String title,
            String description,
            String routeSummary,
            String rideStyle,
            Integer distanceKm,
            Instant startTime,
            double startLat,
            double startLng,
            double endLat,
            double endLng,
            Integer maxRiders,
            String hostPhone
    ) {
        return jdbcTemplate.queryForObject(
                """
                insert into public.rides (
                    creator_id, title, description, route_summary, ride_style,
                    distance_km, start_time, start_lat, start_lng, end_lat, end_lng,
                    max_riders, host_phone, status
                )
                values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'planned')
                returning id
                """,
                Long.class,
                creatorId,
                title,
                description,
                routeSummary,
                rideStyle,
                distanceKm,
                Timestamp.from(startTime),
                startLat,
                startLng,
                endLat,
                endLng,
                maxRiders,
                hostPhone
        );
    }

    public void updateRide(
            Long rideId,
            String title,
            String description,
            String routeSummary,
            String rideStyle,
            Integer distanceKm,
            Instant startTime,
            double startLat,
            double startLng,
            double endLat,
            double endLng,
            Integer maxRiders,
            String status,
            String hostPhone
    ) {
        jdbcTemplate.update(
                """
                update public.rides
                set title = ?,
                    description = ?,
                    route_summary = ?,
                    ride_style = ?,
                    distance_km = ?,
                    start_time = ?,
                    start_lat = ?,
                    start_lng = ?,
                    end_lat = ?,
                    end_lng = ?,
                    max_riders = ?,
                    status = ?,
                    host_phone = ?,
                    completed_at = case
                        when ? = 'completed' and status <> 'completed' then now()
                        when ? <> 'completed' then null
                        else completed_at
                    end
                where id = ?
                """,
                title,
                description,
                routeSummary,
                rideStyle,
                distanceKm,
                Timestamp.from(startTime),
                startLat,
                startLng,
                endLat,
                endLng,
                maxRiders,
                status,
                hostPhone,
                status,
                status,
                rideId
        );
    }

    public String insertHostParticipantReturningJoinedAt(Long rideId, Long hostRiderId) {
        Timestamp ts = jdbcTemplate.queryForObject(
                """
                insert into public.ride_participants (ride_id, rider_id, role, status)
                values (?, ?, 'host', 'joined')
                returning joined_at
                """,
                Timestamp.class,
                rideId,
                hostRiderId
        );
        return ts != null ? ts.toInstant().toString() : Instant.now().toString();
    }

    public void insertRideTagsBatch(Long rideId, List<Long> optionIds) {
        if (optionIds == null || optionIds.isEmpty()) {
            return;
        }
        List<String> tuples = new ArrayList<>(optionIds.size());
        List<Object> params = new ArrayList<>(optionIds.size() * 2);
        for (Long optionId : optionIds) {
            tuples.add("(?, ?)");
            params.add(rideId);
            params.add(optionId);
        }
        String sql = "insert into public.ride_preference_tags (ride_id, option_id) values "
                + String.join(",", tuples)
                + " on conflict do nothing";
        jdbcTemplate.update(sql, params.toArray());
    }

    public void deleteRideTags(Long rideId) {
        jdbcTemplate.update("delete from public.ride_preference_tags where ride_id = ?", rideId);
    }

    public List<RideStopDto> insertRideStopsBatch(Long rideId, List<PreparedStopRow> stops) {
        if (stops == null || stops.isEmpty()) {
            return List.of();
        }
        List<String> tuples = new ArrayList<>(stops.size());
        List<Object> params = new ArrayList<>(stops.size() * 7);
        for (PreparedStopRow stop : stops) {
            tuples.add("(?, ?, ?, ?, ?, ?, ?)");
            params.add(rideId);
            params.add(stop.name());
            params.add(stop.stopType());
            params.add(stop.lat());
            params.add(stop.lng());
            params.add(stop.orderIndex());
            params.add(stop.arrivalTs());
        }
        String sql = """
                insert into public.ride_stops (
                    ride_id, name, stop_type, lat, lng, order_index, planned_arrival
                )
                values %s
                returning id, name, stop_type, lat, lng, order_index, planned_arrival
                """.formatted(String.join(",", tuples));

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> {
                    Timestamp arrival = rs.getTimestamp("planned_arrival");
                    return new RideStopDto(
                            rs.getLong("id"),
                            rs.getString("name"),
                            rs.getString("stop_type"),
                            rs.getDouble("lat"),
                            rs.getDouble("lng"),
                            rs.getInt("order_index"),
                            arrival != null ? arrival.toInstant().toString() : null
                    );
                },
                params.toArray()
        );
    }

    public void deleteRideStops(Long rideId) {
        jdbcTemplate.update("delete from public.ride_stops where ride_id = ?", rideId);
    }

    public void upsertParticipantJoined(Long rideId, Long riderId, String role) {
        jdbcTemplate.update(
                """
                insert into public.ride_participants (ride_id, rider_id, role, status)
                values (?, ?, ?, 'joined')
                on conflict (ride_id, rider_id)
                do update set status = 'joined', joined_at = now()
                """,
                rideId,
                riderId,
                role
        );
    }

    public int markParticipantLeft(Long rideId, Long riderId) {
        return jdbcTemplate.update(
                """
                update public.ride_participants
                set status = 'left'
                where ride_id = ? and rider_id = ?
                """,
                rideId,
                riderId
        );
    }

    public int markRideStarted(Long rideId) {
        return jdbcTemplate.update(
                """
                update public.rides
                set status = 'active'
                where id = ? and status = 'planned'
                """,
                rideId
        );
    }

    public int markRideCompleted(Long rideId, Integer finalDistanceKm) {
        return jdbcTemplate.update(
                """
                update public.rides
                set status = 'completed',
                    completed_at = coalesce(completed_at, now()),
                    distance_km = coalesce(?, distance_km)
                where id = ? and status in ('planned', 'active')
                """,
                finalDistanceKm,
                rideId
        );
    }

    public int autoActivateDuePlannedRides(int graceMinutes) {
        return autoActivateDuePlannedRideIds(graceMinutes).size();
    }

    public List<Long> autoActivateDuePlannedRideIds(int graceMinutes) {
        return jdbcTemplate.query(
                """
                update public.rides
                set status = 'active'
                where status = 'planned'
                  and start_time <= now() - make_interval(mins => ?)
                returning id
                """,
                (rs, rowNum) -> rs.getLong("id"),
                graceMinutes
        );
    }

    private RideSummaryDto mapRideSummary(ResultSet rs) throws SQLException {
        String friendsCsv = rs.getString("joined_friend_usernames_csv");
        List<String> friendUsernames = (friendsCsv == null || friendsCsv.isBlank())
                ? List.of()
                : List.of(friendsCsv.split(","));
        return new RideSummaryDto(
                rs.getLong("id"),
                rs.getLong("creator_id"),
                rs.getString("host_username"),
                rs.getString("host_avatar_url"),
                rs.getString("title"),
                rs.getString("description"),
                rs.getString("route_summary"),
                rs.getString("ride_style"),
                (Integer) rs.getObject("distance_km"),
                (Integer) rs.getObject("max_riders"),
                rs.getInt("participant_count"),
                rs.getInt("stop_count"),
                rs.getBoolean("joined_by_me"),
                rs.getString("status"),
                rs.getTimestamp("start_time").toInstant().toString(),
                new ArrayList<>(),
                rs.getBoolean("hosted_by_friend"),
                rs.getInt("joined_friend_count"),
                friendUsernames
        );
    }

    private List<RideSummaryDto> attachTagsToRides(List<RideSummaryDto> base) {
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
                        r.id(),
                        r.creatorId(),
                        r.hostUsername(),
                        r.hostAvatarUrl(),
                        r.title(),
                        r.description(),
                        r.routeSummary(),
                        r.rideStyle(),
                        r.distanceKm(),
                        r.maxRiders(),
                        r.participantCount(),
                        r.stopCount(),
                        r.joinedByMe(),
                        r.status(),
                        r.startTime(),
                        tagMap.getOrDefault(r.id(), List.of()),
                        r.hostedByFriend(),
                        r.joinedFriendCount(),
                        r.joinedFriendUsernames()
                ))
                .toList();
    }
}
