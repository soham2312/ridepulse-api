package com.ridepulse.api.repository;

import com.ridepulse.api.dto.ApiDtos.FriendRequestItemDto;
import com.ridepulse.api.dto.ApiDtos.FriendSuggestionDto;
import com.ridepulse.api.dto.ApiDtos.FriendSummaryDto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Pure SQL repository for {@code public.rider_friendships}.
 * Enforces canonical {@code (low_rider_id < high_rider_id)} ordering on all lookups and writes.
 */
@Repository
public class FriendRepository {

    public record FriendshipRow(
            Long id,
            Long lowRiderId,
            Long highRiderId,
            Long requesterRiderId,
            String status,
            Instant createdAt,
            Instant respondedAt
    ) {}

    private final JdbcTemplate jdbcTemplate;

    public FriendRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public static long lowId(Long riderA, Long riderB) {
        return Math.min(riderA, riderB);
    }

    public static long highId(Long riderA, Long riderB) {
        return Math.max(riderA, riderB);
    }

    public static String mapStatusForCaller(Optional<FriendshipRow> pairOpt, Long callerRiderId) {
        if (pairOpt.isEmpty()) {
            return "NONE";
        }
        FriendshipRow row = pairOpt.get();
        return switch (row.status()) {
            case "ACCEPTED" -> "FRIENDS";
            case "BLOCKED" -> "BLOCKED";
            case "PENDING" -> row.requesterRiderId().equals(callerRiderId)
                    ? "PENDING_SENT"
                    : "PENDING_RECEIVED";
            default -> "NONE";
        };
    }

    public Optional<FriendshipRow> findPair(Long riderA, Long riderB) {
        if (riderA == null || riderB == null || riderA.equals(riderB)) {
            return Optional.empty();
        }
        long low = lowId(riderA, riderB);
        long high = highId(riderA, riderB);
        List<FriendshipRow> rows = jdbcTemplate.query(
                """
                select id, low_rider_id, high_rider_id, requester_rider_id, status, created_at, responded_at
                from public.rider_friendships
                where low_rider_id = ? and high_rider_id = ?
                """,
                (rs, rowNum) -> {
                    Timestamp respondedTs = rs.getTimestamp("responded_at");
                    return new FriendshipRow(
                            rs.getLong("id"),
                            rs.getLong("low_rider_id"),
                            rs.getLong("high_rider_id"),
                            rs.getLong("requester_rider_id"),
                            rs.getString("status"),
                            rs.getTimestamp("created_at").toInstant(),
                            respondedTs != null ? respondedTs.toInstant() : null
                    );
                },
                low,
                high
        );
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    public void insertPendingRequest(Long riderA, Long riderB, Long requesterRiderId) {
        long low = lowId(riderA, riderB);
        long high = highId(riderA, riderB);
        jdbcTemplate.update(
                """
                insert into public.rider_friendships (
                    low_rider_id,
                    high_rider_id,
                    requester_rider_id,
                    status
                )
                values (?, ?, ?, 'PENDING')
                """,
                low,
                high,
                requesterRiderId
        );
    }

    public int acceptFriendship(Long riderA, Long riderB) {
        long low = lowId(riderA, riderB);
        long high = highId(riderA, riderB);
        return jdbcTemplate.update(
                """
                update public.rider_friendships
                set status = 'ACCEPTED',
                    responded_at = now()
                where low_rider_id = ?
                  and high_rider_id = ?
                  and status = 'PENDING'
                """,
                low,
                high
        );
    }

    public int deleteFriendship(Long riderA, Long riderB) {
        long low = lowId(riderA, riderB);
        long high = highId(riderA, riderB);
        return jdbcTemplate.update(
                """
                delete from public.rider_friendships
                where low_rider_id = ? and high_rider_id = ?
                """,
                low,
                high
        );
    }

    public void upsertBlocked(Long riderA, Long riderB, Long blockerRiderId) {
        long low = lowId(riderA, riderB);
        long high = highId(riderA, riderB);
        jdbcTemplate.update(
                """
                insert into public.rider_friendships (
                    low_rider_id,
                    high_rider_id,
                    requester_rider_id,
                    status,
                    responded_at
                )
                values (?, ?, ?, 'BLOCKED', now())
                on conflict (low_rider_id, high_rider_id)
                do update set
                    requester_rider_id = excluded.requester_rider_id,
                    status = 'BLOCKED',
                    responded_at = now()
                """,
                low,
                high,
                blockerRiderId
        );
    }

    public List<FriendSummaryDto> findAcceptedFriends(Long riderId) {
        return jdbcTemplate.query(
                """
                with friend_edges as (
                    select high_rider_id as friend_id, coalesce(responded_at, created_at) as friends_since
                    from public.rider_friendships
                    where low_rider_id = ? and status = 'ACCEPTED'
                    union all
                    select low_rider_id as friend_id, coalesce(responded_at, created_at) as friends_since
                    from public.rider_friendships
                    where high_rider_id = ? and status = 'ACCEPTED'
                )
                select rd.id as rider_id,
                       rd.username,
                       rd.display_name,
                       rd.avatar_url,
                       rd.bike_model,
                       (select count(*)
                        from public.ride_participants rp_me
                        join public.ride_participants rp_fr
                          on rp_fr.ride_id = rp_me.ride_id
                         and rp_fr.rider_id = fe.friend_id
                         and rp_fr.status = 'joined'
                        where rp_me.rider_id = ?
                          and rp_me.status = 'joined') as shared_rides_count,
                       fe.friends_since
                from friend_edges fe
                join public.riders rd on rd.id = fe.friend_id
                order by fe.friends_since desc, rd.username asc
                """,
                (rs, rowNum) -> new FriendSummaryDto(
                        rs.getLong("rider_id"),
                        rs.getString("username"),
                        rs.getString("display_name"),
                        rs.getString("avatar_url"),
                        rs.getString("bike_model"),
                        rs.getInt("shared_rides_count"),
                        rs.getTimestamp("friends_since").toInstant().toString()
                ),
                riderId,
                riderId,
                riderId
        );
    }

    public List<FriendRequestItemDto> findPendingRequests(Long riderId) {
        return jdbcTemplate.query(
                """
                select rf.id as friendship_id,
                       rd.id as other_rider_id,
                       rd.username,
                       rd.display_name,
                       rd.avatar_url,
                       rd.bike_model,
                       case when rf.requester_rider_id = ? then 'OUTGOING' else 'INCOMING' end as direction,
                       rf.created_at
                from public.rider_friendships rf
                join public.riders rd
                  on rd.id = (case when rf.low_rider_id = ? then rf.high_rider_id else rf.low_rider_id end)
                where rf.status = 'PENDING'
                  and (rf.low_rider_id = ? or rf.high_rider_id = ?)
                order by rf.created_at desc, rf.id desc
                """,
                (rs, rowNum) -> new FriendRequestItemDto(
                        rs.getLong("friendship_id"),
                        rs.getLong("other_rider_id"),
                        rs.getString("username"),
                        rs.getString("display_name"),
                        rs.getString("avatar_url"),
                        rs.getString("bike_model"),
                        rs.getString("direction"),
                        rs.getTimestamp("created_at").toInstant().toString()
                ),
                riderId,
                riderId,
                riderId,
                riderId
        );
    }

    public List<FriendSuggestionDto> findSuggestions(Long riderId, int limit) {
        return jdbcTemplate.query(
                """
                with existing_links as (
                    select case when low_rider_id = ? then high_rider_id else low_rider_id end as linked_rider_id
                    from public.rider_friendships
                    where low_rider_id = ? or high_rider_id = ?
                ),
                my_rides as (
                    select rp.ride_id
                    from public.ride_participants rp
                    where rp.rider_id = ? and rp.status = 'joined'
                ),
                my_prefs as (
                    select rpref.option_id
                    from public.rider_preferences rpref
                    where rpref.rider_id = ?
                )
                select rd.id as rider_id,
                       rd.username,
                       rd.display_name,
                       rd.avatar_url,
                       rd.bike_model,
                       (select count(*)
                        from public.ride_participants rp2
                        join my_rides mr on mr.ride_id = rp2.ride_id
                        where rp2.rider_id = rd.id and rp2.status = 'joined') as shared_rides_count,
                       (select count(*)
                        from public.rider_preferences rpref2
                        join my_prefs mp on mp.option_id = rpref2.option_id
                        where rpref2.rider_id = rd.id) as dna_overlap_count
                from public.riders rd
                where rd.id <> ?
                  and rd.onboarding_completed = true
                  and not exists (
                      select 1 from existing_links el where el.linked_rider_id = rd.id
                  )
                order by shared_rides_count desc, dna_overlap_count desc, rd.id asc
                limit ?
                """,
                (rs, rowNum) -> new FriendSuggestionDto(
                        rs.getLong("rider_id"),
                        rs.getString("username"),
                        rs.getString("display_name"),
                        rs.getString("avatar_url"),
                        rs.getString("bike_model"),
                        rs.getInt("shared_rides_count"),
                        rs.getInt("dna_overlap_count")
                ),
                riderId,
                riderId,
                riderId,
                riderId,
                riderId,
                riderId,
                limit
        );
    }

    public Set<Long> findAcceptedFriendIdsAmong(Long callerRiderId, List<Long> candidateIds) {
        if (candidateIds == null || candidateIds.isEmpty()) {
            return Set.of();
        }
        String placeholders = String.join(",", candidateIds.stream().map(id -> "?").toList());
        Object[] args = new Object[3 + candidateIds.size()];
        args[0] = callerRiderId;
        args[1] = callerRiderId;
        args[2] = callerRiderId;
        for (int i = 0; i < candidateIds.size(); i++) {
            args[3 + i] = candidateIds.get(i);
        }
        List<Long> matched = jdbcTemplate.query(
                """
                with friend_ids as (
                    select case when low_rider_id = ? then high_rider_id else low_rider_id end as friend_id
                    from public.rider_friendships
                    where status = 'ACCEPTED'
                      and (low_rider_id = ? or high_rider_id = ?)
                )
                select friend_id
                from friend_ids
                where friend_id in (""" + placeholders + ")",
                (rs, rowNum) -> rs.getLong("friend_id"),
                args
        );
        return new HashSet<>(matched);
    }
}
