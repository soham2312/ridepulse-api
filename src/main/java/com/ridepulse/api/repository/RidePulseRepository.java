package com.ridepulse.api.repository;

import com.ridepulse.api.dto.ApiDtos.CreateRideRequest;
import com.ridepulse.api.dto.ApiDtos.CreateRideStopRequest;
import com.ridepulse.api.dto.ApiDtos.PreferenceCategoryDto;
import com.ridepulse.api.dto.ApiDtos.PreferenceOptionDto;
import com.ridepulse.api.dto.ApiDtos.PublicRiderProfileResponse;
import com.ridepulse.api.dto.ApiDtos.RideDetailResponse;
import com.ridepulse.api.dto.ApiDtos.RideParticipantDto;
import com.ridepulse.api.dto.ApiDtos.RideStopDto;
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
import java.util.Set;

@Repository
public class RidePulseRepository {

    private static final Set<String> ALLOWED_STOP_TYPES = Set.of(
            "meetup", "fuel", "food", "viewpoint", "destination"
    );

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

    public PublicRiderProfileResponse getPublicRiderProfileById(Long targetRiderId, Long viewerRiderId) {
        RiderSummaryDto rider = findRiderById(targetRiderId)
                .orElseThrow(() -> new NoSuchElementException("Rider not found"));
        if (viewerRiderId == null) {
            return new PublicRiderProfileResponse(
                    rider.id(),
                    rider.username(),
                    rider.displayName(),
                    rider.avatarUrl(),
                    rider.bikeModel(),
                    rider.createdAt(),
                    List.of(),
                    List.of()
            );
        }
        List<RiderPreferenceDto> prefs = findRiderPreferences(rider.id());
        List<RideSummaryDto> rides = findRidesForRider(rider.id(), viewerRiderId);
        return new PublicRiderProfileResponse(
                rider.id(),
                rider.username(),
                rider.displayName(),
                rider.avatarUrl(),
                rider.bikeModel(),
                rider.createdAt(),
                prefs,
                rides
        );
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

    public List<RideSummaryDto> findRides(String status, String optionCode, Long viewerRiderId) {
        String normalizedStatus = (status == null || status.isBlank())
                ? "all"
                : status.trim().toLowerCase(Locale.ROOT);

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
                (rs, rowNum) -> mapRideSummary(rs),
                params.toArray()
        );

        return attachTagsToRides(base);
    }

    public RideDetailResponse getRideDetail(Long rideId, Long viewerRiderId) {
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
            throw new NoSuchElementException("Ride not found");
        }

        RideSummaryDto rideWithTags = attachTagsToRides(found).get(0);

        List<RideParticipantDto> participants = jdbcTemplate.query(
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

        List<RideStopDto> stops = jdbcTemplate.query(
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

        return new RideDetailResponse(rideWithTags, participants, stops);
    }

    private record PreparedStop(
            String name,
            String stopType,
            double lat,
            double lng,
            int orderIndex,
            Timestamp arrivalTs,
            String arrivalIso
    ) {}

    /**
     * Executes ride creation, host registration, bulk preference tagging, bulk planned stops,
     * and detail projection in a SINGLE atomic PostgreSQL CTE round-trip (eliminating 15+ cross-region RTTs).
     */
    public RideDetailResponse createRide(Long creatorId, CreateRideRequest req) {
        if (req.title() == null || req.title().isBlank()) {
            throw new IllegalArgumentException("Ride title is required");
        }
        if (req.routeSummary() == null || req.routeSummary().isBlank()) {
            throw new IllegalArgumentException("Route summary is required (e.g. Bangalore -> Coorg)");
        }
        if (req.startTime() == null || req.startTime().isBlank()) {
            throw new IllegalArgumentException("Start date/time is required");
        }

        Instant parsedStart;
        try {
            parsedStart = Instant.parse(req.startTime().trim());
        } catch (Exception ex) {
            throw new IllegalArgumentException("startTime must be an ISO-8601 timestamp (e.g. 2027-02-14T05:30:00Z)");
        }

        if (req.maxRiders() != null && req.maxRiders() < 2) {
            throw new IllegalArgumentException("maxRiders must be at least 2");
        }
        if (req.distanceKm() != null && req.distanceKm() < 1) {
            throw new IllegalArgumentException("distanceKm must be greater than 0");
        }

        List<Long> uniqueOptionIds = req.optionIds() == null
                ? List.of()
                : req.optionIds().stream().distinct().toList();

        String rideStyle = (req.rideStyle() == null || req.rideStyle().isBlank())
                ? "touring"
                : req.rideStyle().trim().toLowerCase(Locale.ROOT);

        double startLat = req.startLat() != null ? req.startLat() : 12.9716;
        double startLng = req.startLng() != null ? req.startLng() : 77.5946;
        double endLat = req.endLat() != null ? req.endLat() : startLat;
        double endLng = req.endLng() != null ? req.endLng() : startLng;

        List<PreparedStop> preparedStops = new ArrayList<>();
        if (req.stops() != null) {
            int orderIndex = 1;
            for (CreateRideStopRequest stop : req.stops()) {
                if (stop.name() == null || stop.name().isBlank()) {
                    continue;
                }
                String stopType = (stop.stopType() == null || !ALLOWED_STOP_TYPES.contains(stop.stopType().trim().toLowerCase(Locale.ROOT)))
                        ? "meetup"
                        : stop.stopType().trim().toLowerCase(Locale.ROOT);

                Timestamp arrivalTs = null;
                String arrivalIso = null;
                if (stop.plannedArrival() != null && !stop.plannedArrival().isBlank()) {
                    try {
                        Instant arrivalInstant = Instant.parse(stop.plannedArrival().trim());
                        arrivalTs = Timestamp.from(arrivalInstant);
                        arrivalIso = arrivalInstant.toString();
                    } catch (Exception ex) {
                        throw new IllegalArgumentException("Stop plannedArrival must be ISO-8601 timestamp");
                    }
                }

                preparedStops.add(new PreparedStop(
                        stop.name().trim(),
                        stopType,
                        stop.lat() != null ? stop.lat() : startLat,
                        stop.lng() != null ? stop.lng() : startLng,
                        orderIndex++,
                        arrivalTs,
                        arrivalIso
                ));
            }
        }

        List<Object> params = new ArrayList<>();
        String validOptsCte;
        if (uniqueOptionIds.isEmpty()) {
            validOptsCte = "select id, code from public.preference_options where false";
        } else {
            String optPlaceholders = String.join(
                    ",",
                    uniqueOptionIds.stream().map(id -> "?::bigint").toList()
            );
            validOptsCte = "select id, code from public.preference_options where is_active = true and id in (" + optPlaceholders + ")";
            params.addAll(uniqueOptionIds);
        }

        String trimmedTitle = req.title().trim();
        String trimmedDesc = trimToNull(req.description());
        String trimmedRoute = req.routeSummary().trim();

        params.add(creatorId);
        params.add(trimmedTitle);
        params.add(trimmedDesc);
        params.add(trimmedRoute);
        params.add(rideStyle);
        params.add(req.distanceKm());
        params.add(Timestamp.from(parsedStart));
        params.add(startLat);
        params.add(startLng);
        params.add(endLat);
        params.add(endLng);
        params.add(req.maxRiders());
        params.add((long) uniqueOptionIds.size());

        // inserted_host parameter
        params.add(creatorId);

        String insertedStopsCte;
        if (preparedStops.isEmpty()) {
            insertedStopsCte = "select null::bigint as id, 0 as order_index where false";
        } else {
            List<String> rowTuples = new ArrayList<>(preparedStops.size());
            for (PreparedStop s : preparedStops) {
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

        // final host lookup parameter
        params.add(creatorId);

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

                    List<RideStopDto> stopDtos = new ArrayList<>(preparedStops.size());
                    for (int i = 0; i < preparedStops.size(); i++) {
                        PreparedStop ps = preparedStops.get(i);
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
                            creatorId,
                            hostUsername,
                            hostAvatarUrl,
                            trimmedTitle,
                            trimmedDesc,
                            trimmedRoute,
                            rideStyle,
                            req.distanceKm(),
                            req.maxRiders(),
                            1,
                            stopDtos.size(),
                            true,
                            "planned",
                            parsedStart.toString(),
                            tagList
                    );

                    RideParticipantDto hostParticipant = new RideParticipantDto(
                            creatorId,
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

        if (rows.isEmpty()) {
            throw new IllegalArgumentException("One or more preference optionIds are invalid or inactive");
        }

        return rows.get(0);
    }

    @Transactional
    public RideDetailResponse joinRide(Long rideId, Long riderId) {
        RideSummaryDto ride = getRideDetail(rideId, riderId).ride();

        if (!"planned".equals(ride.status()) && !"active".equals(ride.status())) {
            throw new IllegalArgumentException("Only upcoming or ongoing rides can be joined");
        }
        if (ride.joinedByMe()) {
            return getRideDetail(rideId, riderId);
        }
        if (ride.maxRiders() != null && ride.participantCount() >= ride.maxRiders()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This ride has reached its maximum rider capacity");
        }

        jdbcTemplate.update(
                """
                insert into public.ride_participants (ride_id, rider_id, role, status)
                values (?, ?, 'rider', 'joined')
                on conflict (ride_id, rider_id)
                do update set status = 'joined', joined_at = now()
                """,
                rideId, riderId
        );

        return getRideDetail(rideId, riderId);
    }

    @Transactional
    public RideDetailResponse leaveRide(Long rideId, Long riderId) {
        RideSummaryDto ride = getRideDetail(rideId, riderId).ride();
        if (ride.creatorId().equals(riderId)) {
            throw new IllegalArgumentException("The ride host cannot leave their own trip");
        }

        jdbcTemplate.update(
                """
                update public.ride_participants
                set status = 'left'
                where ride_id = ? and rider_id = ?
                """,
                rideId, riderId
        );

        return getRideDetail(rideId, riderId);
    }

    private RideSummaryDto mapRideSummary(java.sql.ResultSet rs) throws java.sql.SQLException {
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

    private String trimToNull(String val) {
        if (val == null) return null;
        String trimmed = val.trim();
        return trimmed.isEmpty() ? null : trimmed;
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
