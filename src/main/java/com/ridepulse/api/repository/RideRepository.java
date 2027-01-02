package com.ridepulse.api.repository;

import com.ridepulse.api.dto.ApiDtos.RideDetailResponse;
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
 * Pure SQL data-access layer for {@code public.rides}, {@code public.ride_participants},
 * {@code public.ride_preference_tags}, and {@code public.ride_stops}.
 * Contains zero business validation or transaction orchestration.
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

    public record InsertRideGraphCommand(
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
            List<Long> uniqueOptionIds,
            List<PreparedStopRow> stops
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
        List<Object> params = new ArrayList<>();
        params.add(viewerRiderId == null ? -1L : viewerRiderId);

        StringBuilder sql = new StringBuilder("""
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
                (rs, rowNum) -> mapRideSummary(rs),
                params.toArray()
        );
        return attachTagsToRides(base);
    }

    public List<RideSummaryDto> findRidesForRider(Long targetRiderId, Long viewerRiderId) {
        List<RideSummaryDto> base = jdbcTemplate.query(
                """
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
                viewerRiderId == null ? -1L : viewerRiderId,
                targetRiderId,
                targetRiderId
        );
        return attachTagsToRides(base);
    }

    public Optional<RideSummaryDto> findRideSummaryById(Long rideId, Long viewerRiderId) {
        List<RideSummaryDto> found = jdbcTemplate.query(
                """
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
                       r.status,
                       r.start_time
                from public.rides r
                join public.riders host on host.id = r.creator_id
                where r.id = ?
                """,
                (rs, rowNum) -> mapRideSummary(rs),
                viewerRiderId == null ? -1L : viewerRiderId,
                rideId
        );
        if (found.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(attachTagsToRides(found).get(0));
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

    public Optional<RideDetailResponse> insertRideGraph(InsertRideGraphCommand cmd) {
        List<Object> params = new ArrayList<>();
        String validOptsCte;
        if (cmd.uniqueOptionIds().isEmpty()) {
            validOptsCte = "select id, code from public.preference_options where false";
        } else {
            String optPlaceholders = String.join(
                    ",",
                    cmd.uniqueOptionIds().stream().map(id -> "?::bigint").toList()
            );
            validOptsCte = "select id, code from public.preference_options where is_active = true and id in (" + optPlaceholders + ")";
            params.addAll(cmd.uniqueOptionIds());
        }

        params.add(cmd.creatorId());
        params.add(cmd.title());
        params.add(cmd.description());
        params.add(cmd.routeSummary());
        params.add(cmd.rideStyle());
        params.add(cmd.distanceKm());
        params.add(Timestamp.from(cmd.startTime()));
        params.add(cmd.startLat());
        params.add(cmd.startLng());
        params.add(cmd.endLat());
        params.add(cmd.endLng());
        params.add(cmd.maxRiders());
        params.add((long) cmd.uniqueOptionIds().size());

        params.add(cmd.creatorId());

        String insertedStopsCte;
        if (cmd.stops().isEmpty()) {
            insertedStopsCte = "select null::bigint as id, 0 as order_index where false";
        } else {
            List<String> rowTuples = new ArrayList<>(cmd.stops().size());
            for (PreparedStopRow s : cmd.stops()) {
                rowTuples.add("(?::text, ?::text, ?::double precision, ?::double precision, ?::integer, ?::timestamptz)");
                params.add(s.name());
                params.add(s.stopType());
                params.add(s.lat());
                params.add(s.lng());
                params.add(s.orderIndex());
                params.add(s.arrivalTs());
            }
            insertedStopsCte = """
                    insert into public.ride_stops (ride_id, name, stop_type, lat, lng, order_index, planned_arrival)
                    select ir.id, s.name, s.stop_type, s.lat, s.lng, s.order_index, s.planned_arrival
                    from inserted_ride ir
                    cross join (values %s) as s(name, stop_type, lat, lng, order_index, planned_arrival)
                    returning id, order_index
                    """.formatted(String.join(",", rowTuples));
        }

        params.add(cmd.creatorId());

        String sql = """
                with valid_opts as (
                    %s
                ),
                inserted_ride as (
                    insert into public.rides (
                        creator_id, title, description, route_summary, ride_style,
                        distance_km, start_time, start_lat, start_lng, end_lat, end_lng,
                        max_riders, status
                    )
                    select ?::bigint, ?::text, ?::text, ?::text, ?::text,
                           ?::integer, ?::timestamptz,
                           ?::double precision, ?::double precision,
                           ?::double precision, ?::double precision,
                           ?::integer, 'planned'
                    where (select count(*) from valid_opts) = ?::bigint
                    returning id
                ),
                inserted_host as (
                    insert into public.ride_participants (ride_id, rider_id, role, status)
                    select id, ?::bigint, 'host', 'joined'
                    from inserted_ride
                    returning ride_id, joined_at
                ),
                inserted_tags as (
                    insert into public.ride_preference_tags (ride_id, option_id)
                    select ir.id, vo.id
                    from inserted_ride ir
                    cross join valid_opts vo
                    on conflict do nothing
                ),
                inserted_stops as (
                    %s
                )
                select ir.id as ride_id,
                       ih.joined_at as host_joined_at,
                       rd.username,
                       rd.display_name,
                       rd.avatar_url,
                       rd.bike_model,
                       (select coalesce(string_agg(code, ',' order by code), '') from valid_opts) as tag_codes,
                       (select coalesce(string_agg(id::text, ',' order by order_index), '') from inserted_stops) as stop_ids
                from inserted_ride ir
                join inserted_host ih on ih.ride_id = ir.id
                join public.riders rd on rd.id = ?::bigint
                """.formatted(validOptsCte, insertedStopsCte);

        List<RideDetailResponse> rows = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> {
                    long newRideId = rs.getLong("ride_id");
                    String hostUsername = rs.getString("username");
                    String hostDisplayName = rs.getString("display_name");
                    String hostAvatarUrl = rs.getString("avatar_url");
                    String hostBikeModel = rs.getString("bike_model");
                    String hostJoinedAt = rs.getTimestamp("host_joined_at").toInstant().toString();

                    String rawTags = rs.getString("tag_codes");
                    List<String> tagList = (rawTags == null || rawTags.isEmpty())
                            ? List.of()
                            : List.of(rawTags.split(","));

                    String rawStopIds = rs.getString("stop_ids");
                    String[] stopIdParts = (rawStopIds == null || rawStopIds.isEmpty())
                            ? new String[0]
                            : rawStopIds.split(",");

                    List<RideStopDto> stopDtos = new ArrayList<>(cmd.stops().size());
                    for (int i = 0; i < cmd.stops().size(); i++) {
                        PreparedStopRow ps = cmd.stops().get(i);
                        long stopId = i < stopIdParts.length ? Long.parseLong(stopIdParts[i]) : (i + 1L);
                        stopDtos.add(new RideStopDto(
                                stopId,
                                ps.name(),
                                ps.stopType(),
                                ps.lat(),
                                ps.lng(),
                                ps.orderIndex(),
                                ps.arrivalIso()
                        ));
                    }

                    RideSummaryDto summary = new RideSummaryDto(
                            newRideId,
                            cmd.creatorId(),
                            hostUsername,
                            hostAvatarUrl,
                            cmd.title(),
                            cmd.description(),
                            cmd.routeSummary(),
                            cmd.rideStyle(),
                            cmd.distanceKm(),
                            cmd.maxRiders(),
                            1,
                            stopDtos.size(),
                            true,
                            "planned",
                            cmd.startTime().toString(),
                            tagList
                    );

                    RideParticipantDto hostParticipant = new RideParticipantDto(
                            cmd.creatorId(),
                            hostUsername,
                            hostDisplayName,
                            hostAvatarUrl,
                            hostBikeModel,
                            "host",
                            hostJoinedAt
                    );

                    return new RideDetailResponse(summary, List.of(hostParticipant), stopDtos);
                },
                params.toArray()
        );

        return rows.stream().findFirst();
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

    private RideSummaryDto mapRideSummary(ResultSet rs) throws SQLException {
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
                new ArrayList<>()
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
                        tagMap.getOrDefault(r.id(), List.of())
                ))
                .toList();
    }
}
