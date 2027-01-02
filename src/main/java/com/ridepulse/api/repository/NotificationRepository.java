package com.ridepulse.api.repository;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ridepulse.api.dto.ApiDtos.CallbackRequestItemDto;
import com.ridepulse.api.dto.ApiDtos.FieldChangeDto;
import com.ridepulse.api.dto.ApiDtos.NotificationDto;
import com.ridepulse.api.dto.ApiDtos.RideChangeSummaryDto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

/**
 * Pure fine-grained SQL data-access layer for {@code public.ride_change_events} and
 * {@code public.notifications}. Contains strictly single-table database calls and row
 * mappers — zero business validation or transaction management.
 */
@Repository
public class NotificationRepository {

    private static final TypeReference<List<FieldChangeDto>> CHANGES_LIST_TYPE =
            new TypeReference<>() {};

    public record NotificationCounts(
            long unreadCount,
            long pendingActionCount
    ) {}

    public record NotificationLookupRow(
            Long id,
            Long recipientRiderId,
            Long rideId,
            String rideTitle,
            Long rideCreatorId,
            Long changeEventId,
            String type,
            String agreementStatus
    ) {}

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public NotificationRepository(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public Long insertRideChangeEvent(
            Long rideId,
            Long actorRiderId,
            String changeType,
            String hostNote,
            List<FieldChangeDto> changes
    ) {
        return jdbcTemplate.queryForObject(
                """
                insert into public.ride_change_events (
                    ride_id, actor_rider_id, change_type, host_note, changes_json
                )
                values (?, ?, ?, ?, ?::jsonb)
                returning id
                """,
                Long.class,
                rideId,
                actorRiderId,
                changeType,
                hostNote,
                serializeChanges(changes)
        );
    }

    public List<NotificationDto> insertFanOutNotificationsBatch(
            Long rideId,
            String rideTitle,
            Long changeEventId,
            Long actorRiderId,
            String actorUsername,
            String actorDisplayName,
            String changeType,
            String title,
            String message,
            String hostNote,
            String hostPhone,
            List<FieldChangeDto> changes,
            String initialAgreementStatus
    ) {
        List<FieldChangeDto> safeChanges = changes != null ? changes : List.of();
        return jdbcTemplate.query(
                """
                insert into public.notifications (
                    recipient_rider_id,
                    actor_rider_id,
                    ride_id,
                    change_event_id,
                    type,
                    title,
                    message,
                    agreement_status
                )
                select rp.rider_id,
                       ?,
                       ?,
                       ?,
                       ?,
                       ?,
                       ?,
                       ?
                from public.ride_participants rp
                where rp.ride_id = ?
                  and rp.status = 'joined'
                  and rp.rider_id <> ?
                returning id, recipient_rider_id, created_at
                """,
                (rs, rowNum) -> new NotificationDto(
                        rs.getLong("id"),
                        rs.getLong("recipient_rider_id"),
                        rideId,
                        rideTitle,
                        changeEventId,
                        changeType,
                        actorRiderId,
                        actorUsername,
                        actorDisplayName,
                        title,
                        message,
                        hostNote,
                        hostPhone,
                        safeChanges,
                        initialAgreementStatus,
                        null,
                        null,
                        false,
                        rs.getTimestamp("created_at").toInstant().toString(),
                        null
                ),
                actorRiderId,
                rideId,
                changeEventId,
                changeType,
                title,
                message,
                initialAgreementStatus,
                rideId,
                actorRiderId
        );
    }

    public List<NotificationDto> findNotificationsForRider(Long recipientRiderId, int limit) {
        return jdbcTemplate.query(
                """
                select n.id,
                       n.recipient_rider_id,
                       n.ride_id,
                       r.title as ride_title,
                       n.change_event_id,
                       n.type,
                       n.actor_rider_id,
                       actor.username as actor_username,
                       actor.display_name as actor_display_name,
                       n.title,
                       n.message,
                       rce.host_note,
                       case
                         when r.id is not null
                           and (
                               r.creator_id = n.recipient_rider_id
                               or exists (
                                   select 1 from public.ride_participants rp
                                   where rp.ride_id = r.id
                                     and rp.rider_id = n.recipient_rider_id
                                     and rp.status = 'joined'
                               )
                           )
                         then r.host_phone
                         else null
                       end as visible_host_phone,
                       coalesce(rce.changes_json, '[]'::jsonb)::text as changes_json_text,
                       n.agreement_status,
                       n.callback_phone,
                       n.callback_note,
                       n.is_read,
                       n.created_at,
                       n.responded_at
                from public.notifications n
                left join public.rides r on r.id = n.ride_id
                join public.riders actor on actor.id = n.actor_rider_id
                left join public.ride_change_events rce on rce.id = n.change_event_id
                where n.recipient_rider_id = ?
                order by n.created_at desc, n.id desc
                limit ?
                """,
                (rs, rowNum) -> mapNotificationDto(rs),
                recipientRiderId,
                limit
        );
    }

    public Optional<NotificationDto> findNotificationDtoById(Long notificationId, Long recipientRiderId) {
        List<NotificationDto> found = jdbcTemplate.query(
                """
                select n.id,
                       n.recipient_rider_id,
                       n.ride_id,
                       r.title as ride_title,
                       n.change_event_id,
                       n.type,
                       n.actor_rider_id,
                       actor.username as actor_username,
                       actor.display_name as actor_display_name,
                       n.title,
                       n.message,
                       rce.host_note,
                       case
                         when r.id is not null
                           and (
                               r.creator_id = n.recipient_rider_id
                               or exists (
                                   select 1 from public.ride_participants rp
                                   where rp.ride_id = r.id
                                     and rp.rider_id = n.recipient_rider_id
                                     and rp.status = 'joined'
                               )
                           )
                         then r.host_phone
                         else null
                       end as visible_host_phone,
                       coalesce(rce.changes_json, '[]'::jsonb)::text as changes_json_text,
                       n.agreement_status,
                       n.callback_phone,
                       n.callback_note,
                       n.is_read,
                       n.created_at,
                       n.responded_at
                from public.notifications n
                left join public.rides r on r.id = n.ride_id
                join public.riders actor on actor.id = n.actor_rider_id
                left join public.ride_change_events rce on rce.id = n.change_event_id
                where n.id = ? and n.recipient_rider_id = ?
                """,
                (rs, rowNum) -> mapNotificationDto(rs),
                notificationId,
                recipientRiderId
        );
        return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
    }

    public NotificationCounts countUnreadAndPendingForRider(Long recipientRiderId) {
        List<NotificationCounts> rows = jdbcTemplate.query(
                """
                select count(*) filter (where is_read = false) as unread_count,
                       count(*) filter (where agreement_status = 'PENDING') as pending_count
                from public.notifications
                where recipient_rider_id = ?
                  and (is_read = false or agreement_status = 'PENDING')
                """,
                (rs, rowNum) -> new NotificationCounts(
                        rs.getLong("unread_count"),
                        rs.getLong("pending_count")
                ),
                recipientRiderId
        );
        return rows.isEmpty() ? new NotificationCounts(0L, 0L) : rows.get(0);
    }

    public Optional<NotificationLookupRow> findNotificationForResponse(Long notificationId) {
        List<NotificationLookupRow> rows = jdbcTemplate.query(
                """
                select n.id,
                       n.recipient_rider_id,
                       n.ride_id,
                       r.title as ride_title,
                       r.creator_id as ride_creator_id,
                       n.change_event_id,
                       n.type,
                       n.agreement_status
                from public.notifications n
                left join public.rides r on r.id = n.ride_id
                where n.id = ?
                """,
                (rs, rowNum) -> new NotificationLookupRow(
                        rs.getLong("id"),
                        rs.getLong("recipient_rider_id"),
                        (Long) rs.getObject("ride_id"),
                        rs.getString("ride_title"),
                        (Long) rs.getObject("ride_creator_id"),
                        (Long) rs.getObject("change_event_id"),
                        rs.getString("type"),
                        rs.getString("agreement_status")
                ),
                notificationId
        );
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    public void updateNotificationAgreementResponse(
            Long notificationId,
            Long recipientRiderId,
            String agreementStatus,
            String callbackPhone,
            String callbackNote
    ) {
        jdbcTemplate.update(
                """
                update public.notifications
                set agreement_status = ?,
                    callback_phone = ?,
                    callback_note = ?,
                    is_read = true,
                    responded_at = now()
                where id = ? and recipient_rider_id = ?
                """,
                agreementStatus,
                callbackPhone,
                callbackNote,
                notificationId,
                recipientRiderId
        );
    }

    public NotificationDto insertHostCallbackNotification(
            Long hostRiderId,
            Long actorRiderId,
            String actorUsername,
            String actorDisplayName,
            Long rideId,
            String rideTitle,
            Long changeEventId,
            String title,
            String message,
            String callbackPhone,
            String callbackNote
    ) {
        return insertHostAlertNotification(
                hostRiderId,
                actorRiderId,
                actorUsername,
                actorDisplayName,
                rideId,
                rideTitle,
                changeEventId,
                "CALLBACK_REQUESTED",
                title,
                message,
                callbackPhone,
                callbackNote
        );
    }

    public NotificationDto insertHostMembershipNotification(
            Long hostRiderId,
            Long actorRiderId,
            String actorUsername,
            String actorDisplayName,
            Long rideId,
            String rideTitle,
            String type,
            String title,
            String message
    ) {
        return insertHostAlertNotification(
                hostRiderId,
                actorRiderId,
                actorUsername,
                actorDisplayName,
                rideId,
                rideTitle,
                null,
                type,
                title,
                message,
                null,
                null
        );
    }

    public NotificationDto insertRiderFriendNotification(
            Long recipientRiderId,
            Long actorRiderId,
            String actorUsername,
            String actorDisplayName,
            String type,
            String title,
            String message
    ) {
        return insertHostAlertNotification(
                recipientRiderId,
                actorRiderId,
                actorUsername,
                actorDisplayName,
                null,
                null,
                null,
                type,
                title,
                message,
                null,
                null
        );
    }

    public NotificationDto insertRideInviteNotification(
            Long recipientFriendRiderId,
            Long actorRiderId,
            String actorUsername,
            String actorDisplayName,
            Long rideId,
            String rideTitle,
            String title,
            String message
    ) {
        return insertHostAlertNotification(
                recipientFriendRiderId,
                actorRiderId,
                actorUsername,
                actorDisplayName,
                rideId,
                rideTitle,
                null,
                "TRIP_INVITE",
                title,
                message,
                null,
                null
        );
    }

    private NotificationDto insertHostAlertNotification(
            Long hostRiderId,
            Long actorRiderId,
            String actorUsername,
            String actorDisplayName,
            Long rideId,
            String rideTitle,
            Long changeEventId,
            String type,
            String title,
            String message,
            String callbackPhone,
            String callbackNote
    ) {
        return jdbcTemplate.queryForObject(
                """
                insert into public.notifications (
                    recipient_rider_id,
                    actor_rider_id,
                    ride_id,
                    change_event_id,
                    type,
                    title,
                    message,
                    agreement_status,
                    callback_phone,
                    callback_note,
                    is_read
                )
                values (?, ?, ?, ?, ?, ?, ?, 'NONE', ?, ?, false)
                returning id, created_at
                """,
                (rs, rowNum) -> new NotificationDto(
                        rs.getLong("id"),
                        hostRiderId,
                        rideId,
                        rideTitle,
                        changeEventId,
                        type,
                        actorRiderId,
                        actorUsername,
                        actorDisplayName,
                        title,
                        message,
                        null,
                        null,
                        List.of(),
                        "NONE",
                        callbackPhone,
                        callbackNote,
                        false,
                        rs.getTimestamp("created_at").toInstant().toString(),
                        null
                ),
                hostRiderId,
                actorRiderId,
                rideId,
                changeEventId,
                type,
                title,
                message,
                callbackPhone,
                callbackNote
        );
    }

    public int markNotificationRead(Long notificationId, Long recipientRiderId) {
        return jdbcTemplate.update(
                """
                update public.notifications
                set is_read = true
                where id = ? and recipient_rider_id = ?
                """,
                notificationId,
                recipientRiderId
        );
    }

    public int markFriendRequestsFromActorRead(Long recipientRiderId, Long actorRiderId) {
        return jdbcTemplate.update(
                """
                update public.notifications
                set is_read = true
                where recipient_rider_id = ?
                  and actor_rider_id = ?
                  and type = 'FRIEND_REQUEST_RECEIVED'
                  and is_read = false
                """,
                recipientRiderId,
                actorRiderId
        );
    }

    public int clearPendingAgreementsForCompletedRide(Long rideId) {
        return jdbcTemplate.update(
                """
                update public.notifications
                set agreement_status = 'NONE',
                    is_read = true
                where ride_id = ?
                  and agreement_status = 'PENDING'
                """,
                rideId
        );
    }

    public int markAllNotificationsRead(Long recipientRiderId) {
        return jdbcTemplate.update(
                """
                update public.notifications
                set is_read = true
                where recipient_rider_id = ? and is_read = false
                """,
                recipientRiderId
        );
    }

    public Optional<RideChangeSummaryDto> findLatestChangeSummaryForRide(
            Long rideId,
            Long viewerRiderId,
            Long rideCreatorId
    ) {
        List<RideChangeSummaryDto> found = jdbcTemplate.query(
                """
                with latest_event as (
                    select rce.id,
                           rce.change_type,
                           actor.username as actor_username,
                           rce.host_note,
                           rce.changes_json::text as changes_json_text,
                           rce.created_at
                    from public.ride_change_events rce
                    join public.riders actor on actor.id = rce.actor_rider_id
                    where rce.ride_id = ?
                    order by rce.created_at desc, rce.id desc
                    limit 1
                )
                select le.id,
                       le.change_type,
                       le.actor_username,
                       le.host_note,
                       le.changes_json_text,
                       le.created_at,
                       count(n.id) filter (where n.type in ('TRIP_UPDATED', 'TRIP_CANCELLED')) as total_notified,
                       count(n.id) filter (where n.type = 'TRIP_UPDATED' and n.agreement_status = 'AGREED') as agreed_count,
                       count(n.id) filter (where n.type = 'TRIP_UPDATED' and n.agreement_status = 'CALLBACK_REQUESTED') as callback_count,
                       count(n.id) filter (where n.type = 'TRIP_UPDATED' and n.agreement_status = 'PENDING') as pending_count,
                       max(n.id) filter (where n.type in ('TRIP_UPDATED', 'TRIP_CANCELLED') and n.recipient_rider_id = ?) as my_notif_id,
                       max(n.agreement_status) filter (where n.type in ('TRIP_UPDATED', 'TRIP_CANCELLED') and n.recipient_rider_id = ?) as my_agreement_status
                from latest_event le
                left join public.notifications n on n.change_event_id = le.id
                group by le.id, le.change_type, le.actor_username, le.host_note, le.changes_json_text, le.created_at
                """,
                (rs, rowNum) -> {
                    Long changeEventId = rs.getLong("id");
                    int callbackCount = rs.getInt("callback_count");
                    List<CallbackRequestItemDto> callbackItems = List.of();
                    if (viewerRiderId != null
                            && viewerRiderId.equals(rideCreatorId)
                            && callbackCount > 0) {
                        callbackItems = findCallbackRequestsForChangeEvent(changeEventId);
                    }
                    return new RideChangeSummaryDto(
                            changeEventId,
                            rs.getString("change_type"),
                            rs.getString("actor_username"),
                            rs.getString("host_note"),
                            deserializeChanges(rs.getString("changes_json_text")),
                            rs.getTimestamp("created_at").toInstant().toString(),
                            rs.getInt("total_notified"),
                            rs.getInt("agreed_count"),
                            callbackCount,
                            rs.getInt("pending_count"),
                            (Long) rs.getObject("my_notif_id"),
                            rs.getString("my_agreement_status"),
                            callbackItems
                    );
                },
                rideId,
                viewerRiderId == null ? -1L : viewerRiderId,
                viewerRiderId == null ? -1L : viewerRiderId
        );
        return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
    }

    public List<CallbackRequestItemDto> findCallbackRequestsForChangeEvent(Long changeEventId) {
        return jdbcTemplate.query(
                """
                select n.id as notification_id,
                       rd.id as rider_id,
                       rd.username,
                       rd.display_name,
                       rd.avatar_url,
                       n.callback_phone,
                       n.callback_note,
                       n.responded_at
                from public.notifications n
                join public.riders rd on rd.id = n.recipient_rider_id
                where n.change_event_id = ?
                  and n.type = 'TRIP_UPDATED'
                  and n.agreement_status = 'CALLBACK_REQUESTED'
                order by n.responded_at desc nulls last, n.id desc
                """,
                (rs, rowNum) -> {
                    Timestamp respondedTs = rs.getTimestamp("responded_at");
                    return new CallbackRequestItemDto(
                            rs.getLong("notification_id"),
                            rs.getLong("rider_id"),
                            rs.getString("username"),
                            rs.getString("display_name"),
                            rs.getString("avatar_url"),
                            rs.getString("callback_phone"),
                            rs.getString("callback_note"),
                            respondedTs != null ? respondedTs.toInstant().toString() : null
                    );
                },
                changeEventId
        );
    }

    public int purgeCompletedRideChangeEventsOlderThanHours(int graceHours) {
        return jdbcTemplate.update(
                """
                delete from public.ride_change_events rce
                using public.rides r
                where rce.ride_id = r.id
                  and r.status = 'completed'
                  and coalesce(r.completed_at, r.start_time) <= now() - make_interval(hours => ?)
                """,
                graceHours
        );
    }

    public int purgeCompletedRideNotificationsOlderThanHours(int graceHours) {
        return jdbcTemplate.update(
                """
                delete from public.notifications n
                using public.rides r
                where n.ride_id = r.id
                  and r.status = 'completed'
                  and coalesce(r.completed_at, r.start_time) <= now() - make_interval(hours => ?)
                """,
                graceHours
        );
    }

    private NotificationDto mapNotificationDto(ResultSet rs) throws SQLException {
        Timestamp respondedTs = rs.getTimestamp("responded_at");
        return new NotificationDto(
                rs.getLong("id"),
                rs.getLong("recipient_rider_id"),
                (Long) rs.getObject("ride_id"),
                rs.getString("ride_title"),
                (Long) rs.getObject("change_event_id"),
                rs.getString("type"),
                rs.getLong("actor_rider_id"),
                rs.getString("actor_username"),
                rs.getString("actor_display_name"),
                rs.getString("title"),
                rs.getString("message"),
                rs.getString("host_note"),
                rs.getString("visible_host_phone"),
                deserializeChanges(rs.getString("changes_json_text")),
                rs.getString("agreement_status"),
                rs.getString("callback_phone"),
                rs.getString("callback_note"),
                rs.getBoolean("is_read"),
                rs.getTimestamp("created_at").toInstant().toString(),
                respondedTs != null ? respondedTs.toInstant().toString() : null
        );
    }

    private String serializeChanges(List<FieldChangeDto> changes) {
        if (changes == null || changes.isEmpty()) {
            return "[]";
        }
        try {
            return objectMapper.writeValueAsString(changes);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to serialize trip field changes", ex);
        }
    }

    private List<FieldChangeDto> deserializeChanges(String rawJson) {
        if (rawJson == null || rawJson.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(rawJson, CHANGES_LIST_TYPE);
        } catch (Exception ex) {
            return List.of();
        }
    }
}
