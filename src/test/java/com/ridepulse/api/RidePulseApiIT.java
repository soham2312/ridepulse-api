package com.ridepulse.api;

import com.ridepulse.api.dto.ApiDtos.AuthSessionResponse;
import com.ridepulse.api.dto.ApiDtos.CompleteRideRequest;
import com.ridepulse.api.dto.ApiDtos.CompleteSignupRequest;
import com.ridepulse.api.dto.ApiDtos.CreateOptionRequest;
import com.ridepulse.api.dto.ApiDtos.CreateRideRequest;
import com.ridepulse.api.dto.ApiDtos.CreateRideStopRequest;
import com.ridepulse.api.dto.ApiDtos.FriendSuggestionDto;
import com.ridepulse.api.dto.ApiDtos.FriendsOverviewResponse;
import com.ridepulse.api.dto.ApiDtos.FriendshipStatusResponse;
import com.ridepulse.api.dto.ApiDtos.GoogleAuthRequest;
import com.ridepulse.api.dto.ApiDtos.GoogleAuthResponse;
import com.ridepulse.api.dto.ApiDtos.GoogleUserInfo;
import com.ridepulse.api.dto.ApiDtos.InviteFriendsRequest;
import com.ridepulse.api.dto.ApiDtos.InviteFriendsResponse;
import com.ridepulse.api.dto.ApiDtos.NotificationDto;
import com.ridepulse.api.dto.ApiDtos.NotificationFeedResponse;
import com.ridepulse.api.dto.ApiDtos.PreferenceCatalogResponse;
import com.ridepulse.api.dto.ApiDtos.PreferenceOptionDto;
import com.ridepulse.api.dto.ApiDtos.PublicRiderProfileResponse;
import com.ridepulse.api.dto.ApiDtos.RespondNotificationRequest;
import com.ridepulse.api.dto.ApiDtos.RideDetailResponse;
import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.dto.ApiDtos.RiderPreferenceDto;
import com.ridepulse.api.dto.ApiDtos.RiderProfileResponse;
import com.ridepulse.api.dto.ApiDtos.UpdatePreferencesRequest;
import com.ridepulse.api.dto.ApiDtos.UpdateRideRequest;
import com.ridepulse.api.dto.ApiDtos.UpdateRiderRequest;
import com.ridepulse.api.dto.ApiDtos.UsernameAvailabilityResponse;
import com.ridepulse.api.security.GoogleTokenVerifier;
import com.ridepulse.api.service.RideChangeCleanupScheduler;
import com.ridepulse.api.service.RideLifecycleScheduler;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * Full-stack integration test suite exercising Liquibase migrations (001 -> 005),
 * PostgreSQL queries, JWT security guards, Google OAuth onboarding, avatar updates,
 * custom two-level preferences, and ongoing/upcoming/completed trips.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class RidePulseApiIT {

    private static final String DEFAULT_DB_URL = "jdbc:postgresql://localhost:5432/ridepulse_test";
    private static final String DEFAULT_DB_USER = "ridepulse_test";
    private static final String DEFAULT_DB_PASS = "ridepulse_test_pw";

    private static String onboardingToken;
    private static String accessJwt;
    private static List<Long> initialOptionIds;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private RideChangeCleanupScheduler cleanupScheduler;

    @Autowired
    private RideLifecycleScheduler lifecycleScheduler;

    @MockitoBean
    private GoogleTokenVerifier googleTokenVerifier;

    @DynamicPropertySource
    static void configureAndBootstrapDatabase(DynamicPropertyRegistry registry) {
        String url = System.getenv().getOrDefault("SPRING_DATASOURCE_URL", DEFAULT_DB_URL);
        String user = System.getenv().getOrDefault("SPRING_DATASOURCE_USERNAME", DEFAULT_DB_USER);
        String pass = System.getenv().getOrDefault("SPRING_DATASOURCE_PASSWORD", DEFAULT_DB_PASS);

        // Bootstrap minimal `auth.users` stub on vanilla Postgres so legacy Liquibase 001 runs cleanly
        try (Connection conn = DriverManager.getConnection(url, user, pass);
             Statement stmt = conn.createStatement()) {
            stmt.execute("create schema if not exists auth");
            stmt.execute("create table if not exists auth.users (id uuid primary key)");
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to connect to Postgres test database at " + url, ex);
        }

        registry.add("spring.datasource.url", () -> url);
        registry.add("spring.datasource.username", () -> user);
        registry.add("spring.datasource.password", () -> pass);
        registry.add("spring.liquibase.enabled", () -> "true");
        registry.add("app.auth.jwt-secret", () -> "integration-test-jwt-secret-min-32-characters");
    }

    @Test
    @Order(1)
    void healthEndpointReportsConnectedPostgresDatabase() {
        ResponseEntity<Map<String, Object>> res = restTemplate.exchange(
                "/api/health",
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<>() {}
        );

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertNotNull(res.getBody());
        assertEquals("ok", res.getBody().get("status"));
        assertEquals("connected", res.getBody().get("database"));
    }

    @Test
    @Order(2)
    void preferencesCatalogReturnsSeededTwoLevelHierarchyWithSequentialBigintIds() {
        ResponseEntity<PreferenceCatalogResponse> res = restTemplate.getForEntity(
                "/api/preferences",
                PreferenceCatalogResponse.class
        );

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertNotNull(res.getBody());
        assertEquals(7, res.getBody().categories().size());

        List<PreferenceOptionDto> allOptions = res.getBody().categories().stream()
                .flatMap(c -> c.options().stream())
                .toList();
        assertTrue(allOptions.size() >= 30);
        assertTrue(allOptions.stream().allMatch(o -> o.id() != null && o.id() > 0));

        initialOptionIds = allOptions.subList(0, 3).stream().map(PreferenceOptionDto::id).toList();
    }

    @Test
    @Order(3)
    void ridesEndpointFiltersOngoingUpcomingCompletedAndPreferenceTags() {
        ResponseEntity<List<RideSummaryDto>> allRes = restTemplate.exchange(
                "/api/rides?status=all",
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<>() {}
        );
        assertEquals(HttpStatus.OK, allRes.getStatusCode());
        assertNotNull(allRes.getBody());
        assertEquals(17, allRes.getBody().size());

        ResponseEntity<List<RideSummaryDto>> activeRes = restTemplate.exchange(
                "/api/rides?status=active",
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<>() {}
        );
        assertNotNull(activeRes.getBody());
        assertEquals(2, activeRes.getBody().size());

        ResponseEntity<List<RideSummaryDto>> plannedRes = restTemplate.exchange(
                "/api/rides?status=planned",
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<>() {}
        );
        assertNotNull(plannedRes.getBody());
        assertEquals(4, plannedRes.getBody().size());

        ResponseEntity<List<RideSummaryDto>> ghatsRes = restTemplate.exchange(
                "/api/rides?status=all&optionCode=ghats",
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<>() {}
        );
        assertNotNull(ghatsRes.getBody());
        assertFalse(ghatsRes.getBody().isEmpty());
        assertTrue(ghatsRes.getBody().stream().allMatch(r -> r.tags().contains("ghats")));
    }

    @Test
    @Order(4)
    void guestWriteEndpointsRejectUnauthenticatedRequestsWith401() {
        ResponseEntity<String> updateMeRes = restTemplate.exchange(
                "/api/riders/me",
                HttpMethod.PUT,
                new HttpEntity<>(new UpdateRiderRequest("hacker", "Hacker", null, "Bike")),
                String.class
        );
        assertEquals(HttpStatus.UNAUTHORIZED, updateMeRes.getStatusCode());

        ResponseEntity<String> updatePrefsRes = restTemplate.exchange(
                "/api/riders/me/preferences",
                HttpMethod.PUT,
                new HttpEntity<>(new UpdatePreferencesRequest(List.of(1L))),
                String.class
        );
        assertEquals(HttpStatus.UNAUTHORIZED, updatePrefsRes.getStatusCode());

        ResponseEntity<String> addOptRes = restTemplate.postForEntity(
                "/api/preferences/terrain/options",
                new CreateOptionRequest("Custom Road", "Desc"),
                String.class
        );
        assertEquals(HttpStatus.UNAUTHORIZED, addOptRes.getStatusCode());
    }

    @Test
    @Order(5)
    void newGoogleUserReceivesOnboardingTokenWithoutPrematureDatabaseInsert() {
        when(googleTokenVerifier.verify(null, "ya29.it-new-rider"))
                .thenReturn(new GoogleUserInfo("google-it-sub-100", "Aarav Shetty", "https://example.com/aarav.jpg"));

        ResponseEntity<GoogleAuthResponse> authRes = restTemplate.postForEntity(
                "/api/auth/google",
                new GoogleAuthRequest(null, "ya29.it-new-rider"),
                GoogleAuthResponse.class
        );

        assertEquals(HttpStatus.OK, authRes.getStatusCode());
        assertNotNull(authRes.getBody());
        assertEquals("ONBOARDING_REQUIRED", authRes.getBody().status());
        assertNull(authRes.getBody().token());
        assertNotNull(authRes.getBody().onboardingToken());
        assertEquals("Aarav Shetty", authRes.getBody().prefill().displayName());
        assertEquals("aarav_shetty", authRes.getBody().prefill().suggestedUsername());

        onboardingToken = authRes.getBody().onboardingToken();

        // Onboarding token must NOT be accepted on protected endpoints
        HttpHeaders badHeaders = new HttpHeaders();
        badHeaders.setBearerAuth(onboardingToken);
        ResponseEntity<String> meAttempt = restTemplate.exchange(
                "/api/riders/me",
                HttpMethod.GET,
                new HttpEntity<>(badHeaders),
                String.class
        );
        assertEquals(HttpStatus.UNAUTHORIZED, meAttempt.getStatusCode());

        // Check username endpoint works publicly
        ResponseEntity<UsernameAvailabilityResponse> takenCheck = restTemplate.getForEntity(
                "/api/riders/check-username?username=t2w_archive",
                UsernameAvailabilityResponse.class
        );
        assertNotNull(takenCheck.getBody());
        assertFalse(takenCheck.getBody().available());

        ResponseEntity<UsernameAvailabilityResponse> freeCheck = restTemplate.getForEntity(
                "/api/riders/check-username?username=aarav_adv",
                UsernameAvailabilityResponse.class
        );
        assertNotNull(freeCheck.getBody());
        assertTrue(freeCheck.getBody().available());
    }

    @Test
    @Order(6)
    void completeSignupAtomicallyCreatesRiderProfileAvatarAndPreferences() {
        String customSvgAvatar = "data:image/svg+xml;utf8,%3Csvg%20xmlns%3D'http%3A//www.w3.org/2000/svg'/%3E";
        CompleteSignupRequest signupReq = new CompleteSignupRequest(
                onboardingToken,
                "aarav_adv",
                "Aarav Shetty",
                customSvgAvatar,
                "Royal Enfield Himalayan 450",
                initialOptionIds
        );

        ResponseEntity<AuthSessionResponse> res = restTemplate.postForEntity(
                "/api/auth/complete-signup",
                signupReq,
                AuthSessionResponse.class
        );

        assertEquals(HttpStatus.CREATED, res.getStatusCode());
        assertNotNull(res.getBody());
        assertNotNull(res.getBody().token());

        RiderProfileResponse rider = res.getBody().rider();
        assertTrue(rider.id() > 0);
        assertEquals("aarav_adv", rider.username());
        assertEquals(customSvgAvatar, rider.avatarUrl());
        assertEquals("Royal Enfield Himalayan 450", rider.bikeModel());
        assertTrue(rider.onboardingCompleted());
        assertEquals(3, rider.preferences().size());

        accessJwt = res.getBody().token();
    }

    @Test
    @Order(7)
    void returningGoogleUserAuthenticatesDirectlyWithFullProfile() {
        when(googleTokenVerifier.verify(null, "ya29.it-returning-rider"))
                .thenReturn(new GoogleUserInfo("google-it-sub-100", "Aarav Shetty", "https://example.com/aarav.jpg"));

        ResponseEntity<GoogleAuthResponse> authRes = restTemplate.postForEntity(
                "/api/auth/google",
                new GoogleAuthRequest(null, "ya29.it-returning-rider"),
                GoogleAuthResponse.class
        );

        assertEquals(HttpStatus.OK, authRes.getStatusCode());
        assertNotNull(authRes.getBody());
        assertEquals("AUTHENTICATED", authRes.getBody().status());
        assertNotNull(authRes.getBody().token());
        assertEquals("aarav_adv", authRes.getBody().rider().username());
        assertEquals(3, authRes.getBody().rider().preferences().size());
    }

    @Test
    @Order(8)
    void authenticatedRiderUpdatesAvatarBikeAndCustomTwoLevelPreferences() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessJwt);

        // 1. Update avatar, handle, and motorcycle
        UpdateRiderRequest updateReq = new UpdateRiderRequest(
                "aarav_ghats",
                "Aarav S.",
                "https://example.com/new-helmet.png",
                "KTM 390 Adventure"
        );
        ResponseEntity<RiderProfileResponse> updatedProfile = restTemplate.exchange(
                "/api/riders/me",
                HttpMethod.PUT,
                new HttpEntity<>(updateReq, headers),
                RiderProfileResponse.class
        );
        assertEquals(HttpStatus.OK, updatedProfile.getStatusCode());
        assertNotNull(updatedProfile.getBody());
        assertEquals("aarav_ghats", updatedProfile.getBody().username());
        assertEquals("https://example.com/new-helmet.png", updatedProfile.getBody().avatarUrl());
        assertEquals("KTM 390 Adventure", updatedProfile.getBody().bikeModel());

        // 2. Create a custom Level 2 option under `terrain`
        ResponseEntity<PreferenceOptionDto> customOptRes = restTemplate.exchange(
                "/api/preferences/terrain/options",
                HttpMethod.POST,
                new HttpEntity<>(new CreateOptionRequest("Misty Tea Ridges", "High tea estate bends"), headers),
                PreferenceOptionDto.class
        );
        assertEquals(HttpStatus.CREATED, customOptRes.getStatusCode());
        assertNotNull(customOptRes.getBody());
        assertEquals("user", customOptRes.getBody().source());
        Long customOptId = customOptRes.getBody().id();
        assertTrue(customOptId > 0);

        // 3. Save updated Ride DNA preferences including the new custom option
        List<Long> nextIds = List.of(initialOptionIds.get(0), customOptId);
        ResponseEntity<List<RiderPreferenceDto>> prefsRes = restTemplate.exchange(
                "/api/riders/me/preferences",
                HttpMethod.PUT,
                new HttpEntity<>(new UpdatePreferencesRequest(nextIds), headers),
                new ParameterizedTypeReference<>() {}
        );
        assertEquals(HttpStatus.OK, prefsRes.getStatusCode());
        assertNotNull(prefsRes.getBody());
        assertEquals(2, prefsRes.getBody().size());
        assertTrue(prefsRes.getBody().stream().anyMatch(p -> "misty_tea_ridges".equals(p.optionCode())));
    }

    @Test
    @Order(9)
    void cut2PostRideJoinLeaveAndStopsFlowAgainstPostgres() {
        // 1. Guest cannot post or join a ride
        ResponseEntity<String> guestPost = restTemplate.postForEntity(
                "/api/rides",
                new CreateRideRequest("Unauthorized Ride", null, "A -> B", "chill", 100, "2027-03-01T05:00:00Z", null, null, null, null, 10, List.of(), List.of()),
                String.class
        );
        assertEquals(HttpStatus.UNAUTHORIZED, guestPost.getStatusCode());

        // 2. Host creates a new upcoming trip with 2 planned stops and riding style tags
        HttpHeaders hostHeaders = new HttpHeaders();
        hostHeaders.setBearerAuth(accessJwt);

        CreateRideRequest createReq = new CreateRideRequest(
                "Nandi Sunrise & Coffee Run",
                "Early morning twisty climb followed by highway breakfast.",
                "Hebbal -> Nandi Hills -> Devanahalli",
                "spirited",
                140,
                "2027-03-15T00:30:00Z",
                13.0358, 77.5970,
                13.3702, 77.6835,
                10,
                initialOptionIds,
                List.of(
                        new CreateRideStopRequest("Esteem Mall Meetup", "meetup", 13.0475, 77.5934, "2027-03-15T00:30:00Z"),
                        new CreateRideStopRequest("Nandi Peak Viewpoint", "destination", 13.3702, 77.6835, "2027-03-15T02:00:00Z")
                )
        );

        ResponseEntity<RideDetailResponse> createdRes = restTemplate.exchange(
                "/api/rides",
                HttpMethod.POST,
                new HttpEntity<>(createReq, hostHeaders),
                RideDetailResponse.class
        );
        assertEquals(HttpStatus.CREATED, createdRes.getStatusCode());
        assertNotNull(createdRes.getBody());

        Long rideId = createdRes.getBody().ride().id();
        assertEquals("Nandi Sunrise & Coffee Run", createdRes.getBody().ride().title());
        assertEquals(1, createdRes.getBody().ride().participantCount());
        assertEquals(2, createdRes.getBody().ride().stopCount());
        assertTrue(createdRes.getBody().ride().joinedByMe());
        assertEquals(2, createdRes.getBody().stops().size());
        assertEquals("host", createdRes.getBody().participants().get(0).role());

        // 3. Second rider signs up and joins the ride
        when(googleTokenVerifier.verify(null, "ya29.it-second-rider"))
                .thenReturn(new GoogleUserInfo("google-it-sub-200", "Meera Nair", "https://example.com/meera.jpg"));

        GoogleAuthResponse secondAuth = restTemplate.postForEntity(
                "/api/auth/google",
                new GoogleAuthRequest(null, "ya29.it-second-rider"),
                GoogleAuthResponse.class
        ).getBody();
        assertNotNull(secondAuth);

        AuthSessionResponse secondSession = restTemplate.postForEntity(
                "/api/auth/complete-signup",
                new CompleteSignupRequest(secondAuth.onboardingToken(), "meera_ktm", "Meera Nair", null, "KTM Duke 390", initialOptionIds),
                AuthSessionResponse.class
        ).getBody();
        assertNotNull(secondSession);

        HttpHeaders secondHeaders = new HttpHeaders();
        secondHeaders.setBearerAuth(secondSession.token());

        ResponseEntity<RideDetailResponse> joinedRes = restTemplate.exchange(
                "/api/rides/" + rideId + "/join",
                HttpMethod.POST,
                new HttpEntity<>(secondHeaders),
                RideDetailResponse.class
        );
        assertEquals(HttpStatus.OK, joinedRes.getStatusCode());
        assertNotNull(joinedRes.getBody());
        assertEquals(2, joinedRes.getBody().ride().participantCount());
        assertTrue(joinedRes.getBody().ride().joinedByMe());

        // 4. Second rider leaves the ride
        ResponseEntity<RideDetailResponse> leftRes = restTemplate.exchange(
                "/api/rides/" + rideId + "/join",
                HttpMethod.DELETE,
                new HttpEntity<>(secondHeaders),
                RideDetailResponse.class
        );
        assertEquals(HttpStatus.OK, leftRes.getStatusCode());
        assertNotNull(leftRes.getBody());
        assertEquals(1, leftRes.getBody().ride().participantCount());
        assertFalse(leftRes.getBody().ride().joinedByMe());

        // 5. Host cannot leave their own ride
        ResponseEntity<String> hostLeaveRes = restTemplate.exchange(
                "/api/rides/" + rideId + "/join",
                HttpMethod.DELETE,
                new HttpEntity<>(hostHeaders),
                String.class
        );
        assertEquals(HttpStatus.BAD_REQUEST, hostLeaveRes.getStatusCode());
    }

    @Test
    @Order(10)
    void riderProfileByIdEnforcesGuestMinimalViewAndAuthenticatedFullView() {
        HttpHeaders hostHeaders = new HttpHeaders();
        hostHeaders.setBearerAuth(accessJwt);

        RiderProfileResponse me = restTemplate.exchange(
                "/api/riders/me",
                HttpMethod.GET,
                new HttpEntity<>(hostHeaders),
                RiderProfileResponse.class
        ).getBody();
        assertNotNull(me);

        // 1. Logged-out guest receives basic rider info only (no rides or preferences)
        ResponseEntity<PublicRiderProfileResponse> guestRes = restTemplate.getForEntity(
                "/api/riders/" + me.id(),
                PublicRiderProfileResponse.class
        );
        assertEquals(HttpStatus.OK, guestRes.getStatusCode());
        assertNotNull(guestRes.getBody());
        assertEquals(me.id(), guestRes.getBody().id());
        assertEquals(me.username(), guestRes.getBody().username());
        assertTrue(guestRes.getBody().preferences().isEmpty());
        assertTrue(guestRes.getBody().rides().isEmpty());

        // 2. Logged-in rider receives full preferences and hosted/joined rides
        ResponseEntity<PublicRiderProfileResponse> authedRes = restTemplate.exchange(
                "/api/riders/" + me.id(),
                HttpMethod.GET,
                new HttpEntity<>(hostHeaders),
                PublicRiderProfileResponse.class
        );
        assertEquals(HttpStatus.OK, authedRes.getStatusCode());
        assertNotNull(authedRes.getBody());
        assertFalse(authedRes.getBody().preferences().isEmpty());
        assertTrue(authedRes.getBody().rides().stream()
                .anyMatch(r -> "Nandi Sunrise & Coffee Run".equals(r.title())));

        // 3. Unknown numeric ID returns 404
        ResponseEntity<String> missingRes = restTemplate.getForEntity(
                "/api/riders/999999",
                String.class
        );
        assertEquals(HttpStatus.NOT_FOUND, missingRes.getStatusCode());
    }

    @Test
    @Order(11)
    void writePipelineRollsBackAtomicallyAcrossTablesWhenValidationOrOptionFails() {
        HttpHeaders hostHeaders = new HttpHeaders();
        hostHeaders.setBearerAuth(accessJwt);

        // Snapshot current preference count and ride count before failed writes
        RiderProfileResponse beforeMe = restTemplate.exchange(
                "/api/riders/me",
                HttpMethod.GET,
                new HttpEntity<>(hostHeaders),
                RiderProfileResponse.class
        ).getBody();
        assertNotNull(beforeMe);
        int prefCountBefore = beforeMe.preferences().size();

        List<RideSummaryDto> ridesBefore = restTemplate.exchange(
                "/api/rides?status=all",
                HttpMethod.GET,
                new HttpEntity<>(hostHeaders),
                new ParameterizedTypeReference<List<RideSummaryDto>>() {}
        ).getBody();
        assertNotNull(ridesBefore);
        int rideCountBefore = ridesBefore.size();

        // 1. Attempt preference replacement containing a non-existent optionId (999_999L) -> must fail & preserve existing preferences
        ResponseEntity<String> badPrefsRes = restTemplate.exchange(
                "/api/riders/me/preferences",
                HttpMethod.PUT,
                new HttpEntity<>(new UpdatePreferencesRequest(List.of(initialOptionIds.get(0), 999_999L)), hostHeaders),
                String.class
        );
        assertEquals(HttpStatus.BAD_REQUEST, badPrefsRes.getStatusCode());

        RiderProfileResponse afterPrefsMe = restTemplate.exchange(
                "/api/riders/me",
                HttpMethod.GET,
                new HttpEntity<>(hostHeaders),
                RiderProfileResponse.class
        ).getBody();
        assertNotNull(afterPrefsMe);
        assertEquals(prefCountBefore, afterPrefsMe.preferences().size());

        // 2. Attempt ride creation with invalid optionId (999_999L) + stops -> must roll back rides, participants, tags & stops
        CreateRideRequest invalidRideReq = new CreateRideRequest(
                "Rolled Back Ghost Ride",
                "Should never persist",
                "Bangalore -> Nowhere",
                "touring",
                200,
                "2027-04-01T05:00:00Z",
                12.97, 77.59,
                13.05, 77.62,
                8,
                List.of(999_999L),
                List.of(new CreateRideStopRequest("Ghost Stop", "meetup", 12.97, 77.59, null))
        );

        ResponseEntity<String> badRideRes = restTemplate.exchange(
                "/api/rides",
                HttpMethod.POST,
                new HttpEntity<>(invalidRideReq, hostHeaders),
                String.class
        );
        assertEquals(HttpStatus.BAD_REQUEST, badRideRes.getStatusCode());

        List<RideSummaryDto> ridesAfter = restTemplate.exchange(
                "/api/rides?status=all",
                HttpMethod.GET,
                new HttpEntity<>(hostHeaders),
                new ParameterizedTypeReference<List<RideSummaryDto>>() {}
        ).getBody();
        assertNotNull(ridesAfter);
        assertEquals(rideCountBefore, ridesAfter.size());
        assertFalse(ridesAfter.stream().anyMatch(r -> "Rolled Back Ghost Ride".equals(r.title())));
    }

    @Test
    @Order(12)
    void hostTripEditFansOutToAll15RidersSupportsAgreeAndCallbackAndPurgesAfter24hCompletionGrace() {
        HttpHeaders hostHeaders = new HttpHeaders();
        hostHeaders.setBearerAuth(accessJwt);

        // 1. Host creates a pack trip with 20 max riders and privacy-gated hostPhone
        CreateRideRequest createReq = new CreateRideRequest(
                "Coorg Monsoon Pack Expedition",
                "Two-day ghat loop through coffee plantations.",
                "Bangalore -> Kushalnagar -> Madikeri",
                "touring",
                540,
                "2027-05-10T00:00:00Z",
                12.9716, 77.5946,
                12.4244, 75.7382,
                20,
                initialOptionIds,
                List.of(
                        new CreateRideStopRequest("Mysore Road Arch", "meetup", 12.9279, 77.5150, "2027-05-10T00:00:00Z"),
                        new CreateRideStopRequest("Madikeri Fort", "destination", 12.4244, 75.7382, "2027-05-10T06:00:00Z")
                ),
                "+919876543210"
        );

        ResponseEntity<RideDetailResponse> createdRes = restTemplate.exchange(
                "/api/rides",
                HttpMethod.POST,
                new HttpEntity<>(createReq, hostHeaders),
                RideDetailResponse.class
        );
        assertEquals(HttpStatus.CREATED, createdRes.getStatusCode());
        assertNotNull(createdRes.getBody());
        Long rideId = createdRes.getBody().ride().id();
        assertEquals("+919876543210", createdRes.getBody().hostPhone());

        // Guest viewer must NOT see hostPhone
        RideDetailResponse guestDetail = restTemplate.getForEntity(
                "/api/rides/" + rideId,
                RideDetailResponse.class
        ).getBody();
        assertNotNull(guestDetail);
        assertNull(guestDetail.hostPhone());

        // 2. Register and join 15 riders onto the trip
        java.util.List<HttpHeaders> riderHeadersList = new java.util.ArrayList<>(15);
        for (int i = 1; i <= 15; i++) {
            String mockAccess = "ya29.it-pack-rider-" + i;
            String sub = "google-it-pack-sub-" + i;
            String username = String.format("pack_rider_%02d", i);

            when(googleTokenVerifier.verify(null, mockAccess))
                    .thenReturn(new GoogleUserInfo(sub, "Pack Rider " + i, null));

            GoogleAuthResponse gAuth = restTemplate.postForEntity(
                    "/api/auth/google",
                    new GoogleAuthRequest(null, mockAccess),
                    GoogleAuthResponse.class
            ).getBody();
            assertNotNull(gAuth);

            AuthSessionResponse session = restTemplate.postForEntity(
                    "/api/auth/complete-signup",
                    new CompleteSignupRequest(
                            gAuth.onboardingToken(),
                            username,
                            "Pack Rider " + i,
                            null,
                            "Himalayan 450",
                            initialOptionIds
                    ),
                    AuthSessionResponse.class
            ).getBody();
            assertNotNull(session);

            HttpHeaders rh = new HttpHeaders();
            rh.setBearerAuth(session.token());
            riderHeadersList.add(rh);

            ResponseEntity<RideDetailResponse> joinRes = restTemplate.exchange(
                    "/api/rides/" + rideId + "/join",
                    HttpMethod.POST,
                    new HttpEntity<>(rh),
                    RideDetailResponse.class
            );
            assertEquals(HttpStatus.OK, joinRes.getStatusCode());
            assertNotNull(joinRes.getBody());
            assertEquals("+919876543210", joinRes.getBody().hostPhone());
        }

        // Non-host rider cannot update the trip (403 Forbidden)
        UpdateRideRequest unauthorizedEdit = new UpdateRideRequest(
                "Hijacked Title", null, null, null, null, null,
                null, null, null, null, null, null, null, "Nope", null, null
        );
        ResponseEntity<String> forbiddenEditRes = restTemplate.exchange(
                "/api/rides/" + rideId,
                HttpMethod.PUT,
                new HttpEntity<>(unauthorizedEdit, riderHeadersList.get(0)),
                String.class
        );
        assertEquals(HttpStatus.FORBIDDEN, forbiddenEditRes.getStatusCode());

        // 3. Host updates trip details (shifted start time + updated route + host note)
        UpdateRideRequest hostEdit = new UpdateRideRequest(
                null,
                "Updated: rain liners mandatory, rollout shifted by 45 mins.",
                "Bangalore -> Nelamangala -> Hassan -> Madikeri",
                "chill",
                565,
                "2027-05-10T00:45:00Z",
                null, null, null, null,
                20,
                "planned",
                "+919876543210",
                "Heavy rain forecast on Mysore Road — rerouting via Hassan highway.",
                null,
                null
        );
        ResponseEntity<RideDetailResponse> updatedRes = restTemplate.exchange(
                "/api/rides/" + rideId,
                HttpMethod.PUT,
                new HttpEntity<>(hostEdit, hostHeaders),
                RideDetailResponse.class
        );
        assertEquals(HttpStatus.OK, updatedRes.getStatusCode());
        assertNotNull(updatedRes.getBody());
        assertNotNull(updatedRes.getBody().latestChange());
        assertEquals(15, updatedRes.getBody().latestChange().totalNotified());
        assertEquals(0, updatedRes.getBody().latestChange().agreedCount());
        assertEquals(0, updatedRes.getBody().latestChange().callbackRequestedCount());
        assertEquals(15, updatedRes.getBody().latestChange().pendingCount());

        // 4. Verify ALL 15 joined riders received their own independent PENDING TRIP_UPDATED notification
        java.util.List<Long> riderNotificationIds = new java.util.ArrayList<>(15);
        for (int i = 0; i < 15; i++) {
            NotificationFeedResponse feed = restTemplate.exchange(
                    "/api/notifications",
                    HttpMethod.GET,
                    new HttpEntity<>(riderHeadersList.get(i)),
                    NotificationFeedResponse.class
            ).getBody();
            assertNotNull(feed);
            assertEquals(1L, feed.unreadCount());
            assertEquals(1L, feed.pendingActionCount());
            assertEquals(1, feed.notifications().size());

            NotificationDto notif = feed.notifications().get(0);
            assertEquals("TRIP_UPDATED", notif.type());
            assertEquals("PENDING", notif.agreementStatus());
            assertEquals("+919876543210", notif.hostPhone());
            assertEquals(
                    "Heavy rain forecast on Mysore Road — rerouting via Hassan highway.",
                    notif.hostNote()
            );
            assertFalse(notif.changes().isEmpty());
            riderNotificationIds.add(notif.id());
        }

        // 5. Rider #1 clicks Agree -> only Rider #1 becomes AGREED; Rider #2..#15 stay PENDING
        ResponseEntity<NotificationDto> agreeRes = restTemplate.exchange(
                "/api/notifications/" + riderNotificationIds.get(0) + "/respond",
                HttpMethod.POST,
                new HttpEntity<>(new RespondNotificationRequest("AGREE", null, null), riderHeadersList.get(0)),
                NotificationDto.class
        );
        assertEquals(HttpStatus.OK, agreeRes.getStatusCode());
        assertNotNull(agreeRes.getBody());
        assertEquals("AGREED", agreeRes.getBody().agreementStatus());
        assertTrue(agreeRes.getBody().isRead());

        // 6. Rider #2 disagrees and requests a callback -> notifies Host and populates host callback list
        ResponseEntity<NotificationDto> callbackRes = restTemplate.exchange(
                "/api/notifications/" + riderNotificationIds.get(1) + "/respond",
                HttpMethod.POST,
                new HttpEntity<>(
                        new RespondNotificationRequest(
                                "REQUEST_CALLBACK",
                                "+919988776655",
                                "Need pickup confirmation near Nelamangala toll."
                        ),
                        riderHeadersList.get(1)
                ),
                NotificationDto.class
        );
        assertEquals(HttpStatus.OK, callbackRes.getStatusCode());
        assertNotNull(callbackRes.getBody());
        assertEquals("CALLBACK_REQUESTED", callbackRes.getBody().agreementStatus());

        // Rider #3 must still be PENDING
        NotificationFeedResponse rider3Feed = restTemplate.exchange(
                "/api/notifications",
                HttpMethod.GET,
                new HttpEntity<>(riderHeadersList.get(2)),
                NotificationFeedResponse.class
        ).getBody();
        assertNotNull(rider3Feed);
        assertEquals("PENDING", rider3Feed.notifications().get(0).agreementStatus());

        // Host receives CALLBACK_REQUESTED notification and roll-call tally shows 1 Agreed, 1 Callback, 13 Pending
        NotificationFeedResponse hostFeed = restTemplate.exchange(
                "/api/notifications",
                HttpMethod.GET,
                new HttpEntity<>(hostHeaders),
                NotificationFeedResponse.class
        ).getBody();
        assertNotNull(hostFeed);
        assertTrue(hostFeed.notifications().stream().anyMatch(n ->
                "CALLBACK_REQUESTED".equals(n.type())
                        && "pack_rider_02".equals(n.actorUsername())
                        && "+919988776655".equals(n.callbackPhone())
        ));

        RideDetailResponse hostRideView = restTemplate.exchange(
                "/api/rides/" + rideId,
                HttpMethod.GET,
                new HttpEntity<>(hostHeaders),
                RideDetailResponse.class
        ).getBody();
        assertNotNull(hostRideView);
        assertEquals(1, hostRideView.latestChange().agreedCount());
        assertEquals(1, hostRideView.latestChange().callbackRequestedCount());
        assertEquals(13, hostRideView.latestChange().pendingCount());
        assertEquals(1, hostRideView.latestChange().callbackRequests().size());
        assertEquals("pack_rider_02", hostRideView.latestChange().callbackRequests().get(0).username());

        // Non-host rider must NOT see other riders' private callback phone/notes
        RideDetailResponse rider1RideView = restTemplate.exchange(
                "/api/rides/" + rideId,
                HttpMethod.GET,
                new HttpEntity<>(riderHeadersList.get(0)),
                RideDetailResponse.class
        ).getBody();
        assertNotNull(rider1RideView);
        assertTrue(rider1RideView.latestChange().callbackRequests().isEmpty());

        // 7. Complete the ride -> verify 24-hour grace window preserves change events initially, then purges after 24h
        UpdateRideRequest completeReq = new UpdateRideRequest(
                null, null, null, null, null, null,
                null, null, null, null, null, "completed", null, null, null, null
        );
        ResponseEntity<RideDetailResponse> completedRes = restTemplate.exchange(
                "/api/rides/" + rideId,
                HttpMethod.PUT,
                new HttpEntity<>(completeReq, hostHeaders),
                RideDetailResponse.class
        );
        assertEquals(HttpStatus.OK, completedRes.getStatusCode());
        assertEquals("completed", completedRes.getBody().ride().status());

        // Within 24h grace window: scheduler must NOT purge yet
        int purgedImmediately = cleanupScheduler.purgeExpiredCompletedRideChangeEvents();
        assertEquals(0, purgedImmediately);

        Integer eventsBeforeExpiry = jdbcTemplate.queryForObject(
                "select count(*) from public.ride_change_events where ride_id = ?",
                Integer.class,
                rideId
        );
        assertEquals(1, eventsBeforeExpiry);

        // Backdate completed_at to 25 hours ago -> scheduler purges change_events & cascades all 16 notifications
        jdbcTemplate.update(
                "update public.rides set completed_at = now() - interval '25 hours' where id = ?",
                rideId
        );
        int purgedAfterGrace = cleanupScheduler.purgeExpiredCompletedRideChangeEvents();
        assertEquals(1, purgedAfterGrace);

        Integer eventsAfterExpiry = jdbcTemplate.queryForObject(
                "select count(*) from public.ride_change_events where ride_id = ?",
                Integer.class,
                rideId
        );
        Integer notifsAfterExpiry = jdbcTemplate.queryForObject(
                "select count(*) from public.notifications where ride_id = ?",
                Integer.class,
                rideId
        );
        assertEquals(0, eventsAfterExpiry);
        assertEquals(0, notifsAfterExpiry);
    }

    @Test
    @Order(13)
    void friendsLifecycleNotificationsTripRecommendationsAndInvitesWorkEndToEnd() {
        // Onboard 3 riders: Alice, Bob, and Charlie
        record TestRider(Long id, String username, HttpHeaders headers) {}
        java.util.function.BiFunction<String, String, TestRider> onboard = (handle, displayName) -> {
            String token = "ya29.friend-it-" + handle;
            String sub = "google-friend-it-sub-" + handle;
            when(googleTokenVerifier.verify(null, token))
                    .thenReturn(new GoogleUserInfo(sub, displayName, null));
            GoogleAuthResponse gAuth = restTemplate.postForEntity(
                    "/api/auth/google",
                    new GoogleAuthRequest(null, token),
                    GoogleAuthResponse.class
            ).getBody();
            assertNotNull(gAuth);
            AuthSessionResponse session = restTemplate.postForEntity(
                    "/api/auth/complete-signup",
                    new CompleteSignupRequest(
                            gAuth.onboardingToken(),
                            handle,
                            displayName,
                            null,
                            "Interceptor 650",
                            initialOptionIds
                    ),
                    AuthSessionResponse.class
            ).getBody();
            assertNotNull(session);
            HttpHeaders h = new HttpHeaders();
            h.setBearerAuth(session.token());
            return new TestRider(session.rider().id(), handle, h);
        };

        TestRider alice = onboard.apply("alice_friends_it", "Alice Rider");
        TestRider bob = onboard.apply("bob_friends_it", "Bob Rider");
        TestRider charlie = onboard.apply("charlie_friends_it", "Charlie Rider");

        // 1. Suggestions include onboarded riders with Ride DNA overlap before connecting
        ResponseEntity<List<FriendSuggestionDto>> suggestionsBefore = restTemplate.exchange(
                "/api/friends/suggestions",
                HttpMethod.GET,
                new HttpEntity<>(alice.headers()),
                new ParameterizedTypeReference<>() {}
        );
        assertEquals(HttpStatus.OK, suggestionsBefore.getStatusCode());
        assertNotNull(suggestionsBefore.getBody());
        assertTrue(suggestionsBefore.getBody().stream().anyMatch(s -> s.riderId().equals(bob.id())));

        // 2. Alice sends friend request to Bob -> Bob receives FRIEND_REQUEST_RECEIVED notification (rideId == null)
        ResponseEntity<FriendshipStatusResponse> sendRes = restTemplate.exchange(
                "/api/friends/" + bob.id(),
                HttpMethod.POST,
                new HttpEntity<>(alice.headers()),
                FriendshipStatusResponse.class
        );
        assertEquals(HttpStatus.OK, sendRes.getStatusCode());
        assertEquals("PENDING_SENT", sendRes.getBody().status());

        NotificationFeedResponse bobNotifs = restTemplate.exchange(
                "/api/notifications",
                HttpMethod.GET,
                new HttpEntity<>(bob.headers()),
                NotificationFeedResponse.class
        ).getBody();
        assertNotNull(bobNotifs);
        assertTrue(bobNotifs.unreadCount() >= 1);
        assertTrue(bobNotifs.notifications().stream().anyMatch(n ->
                "FRIEND_REQUEST_RECEIVED".equals(n.type())
                        && n.rideId() == null
                        && alice.id().equals(n.actorRiderId())
        ));

        // 3. Bob accepts -> Alice receives FRIEND_REQUEST_ACCEPTED notification and Bob's request notification is marked read
        ResponseEntity<FriendshipStatusResponse> acceptRes = restTemplate.exchange(
                "/api/friends/" + alice.id() + "/accept",
                HttpMethod.POST,
                new HttpEntity<>(bob.headers()),
                FriendshipStatusResponse.class
        );
        assertEquals(HttpStatus.OK, acceptRes.getStatusCode());
        assertEquals("FRIENDS", acceptRes.getBody().status());

        // Mutual auto-accept test: Charlie sends to Alice, Alice sends to Charlie -> auto-accepts to FRIENDS
        restTemplate.exchange(
                "/api/friends/" + alice.id(),
                HttpMethod.POST,
                new HttpEntity<>(charlie.headers()),
                FriendshipStatusResponse.class
        );
        ResponseEntity<FriendshipStatusResponse> autoAcceptRes = restTemplate.exchange(
                "/api/friends/" + charlie.id(),
                HttpMethod.POST,
                new HttpEntity<>(alice.headers()),
                FriendshipStatusResponse.class
        );
        assertEquals(HttpStatus.OK, autoAcceptRes.getStatusCode());
        assertEquals("FRIENDS", autoAcceptRes.getBody().status());

        FriendsOverviewResponse aliceFriends = restTemplate.exchange(
                "/api/friends",
                HttpMethod.GET,
                new HttpEntity<>(alice.headers()),
                FriendsOverviewResponse.class
        ).getBody();
        assertNotNull(aliceFriends);
        assertEquals(2, aliceFriends.friends().size());
        assertTrue(aliceFriends.incomingRequests().isEmpty());
        assertTrue(aliceFriends.outgoingRequests().isEmpty());

        NotificationFeedResponse aliceNotifs = restTemplate.exchange(
                "/api/notifications",
                HttpMethod.GET,
                new HttpEntity<>(alice.headers()),
                NotificationFeedResponse.class
        ).getBody();
        assertNotNull(aliceNotifs);
        assertTrue(aliceNotifs.notifications().stream().anyMatch(n ->
                "FRIEND_REQUEST_ACCEPTED".equals(n.type()) && bob.id().equals(n.actorRiderId())
        ));

        // 4. Bob hosts a trip and Charlie joins it -> Alice sees hostedByFriend=true, joinedFriendCount=1, joinedFriendUsernames=["charlie_friends_it"]
        CreateRideRequest bobTripReq = new CreateRideRequest(
                "Friends Pack Chikmagalur Run",
                "Dawn coffee estate run with the crew.",
                "Bangalore -> Hassan -> Chikmagalur",
                "spirited",
                520,
                "2027-06-15T00:30:00Z",
                12.9716, 77.5946, 13.3161, 75.7720,
                12,
                initialOptionIds,
                List.of(),
                "+919811122233"
        );
        RideDetailResponse bobTrip = restTemplate.exchange(
                "/api/rides",
                HttpMethod.POST,
                new HttpEntity<>(bobTripReq, bob.headers()),
                RideDetailResponse.class
        ).getBody();
        assertNotNull(bobTrip);
        Long bobRideId = bobTrip.ride().id();

        restTemplate.exchange(
                "/api/rides/" + bobRideId + "/join",
                HttpMethod.POST,
                new HttpEntity<>(charlie.headers()),
                RideDetailResponse.class
        );

        List<RideSummaryDto> friendsOnlyFeed = restTemplate.exchange(
                "/api/rides?status=planned&friendsOnly=true&sort=recommended",
                HttpMethod.GET,
                new HttpEntity<>(alice.headers()),
                new ParameterizedTypeReference<List<RideSummaryDto>>() {}
        ).getBody();
        assertNotNull(friendsOnlyFeed);
        assertEquals(1, friendsOnlyFeed.size());
        RideSummaryDto recommended = friendsOnlyFeed.get(0);
        assertEquals(bobRideId, recommended.id());
        assertTrue(recommended.hostedByFriend());
        assertEquals(1, recommended.joinedFriendCount());
        assertEquals(List.of("charlie_friends_it"), recommended.joinedFriendUsernames());

        // 5. Bob invites Alice to the trip -> Alice receives TRIP_INVITE notification
        ResponseEntity<InviteFriendsResponse> inviteRes = restTemplate.exchange(
                "/api/rides/" + bobRideId + "/invite",
                HttpMethod.POST,
                new HttpEntity<>(new InviteFriendsRequest(List.of(alice.id(), charlie.id())), bob.headers()),
                InviteFriendsResponse.class
        );
        // Note: Bob and Charlie are not friends with each other yet, so inviting non-friend Charlie must fail 400!
        assertEquals(HttpStatus.BAD_REQUEST, inviteRes.getStatusCode());

        ResponseEntity<InviteFriendsResponse> validInviteRes = restTemplate.exchange(
                "/api/rides/" + bobRideId + "/invite",
                HttpMethod.POST,
                new HttpEntity<>(new InviteFriendsRequest(List.of(alice.id())), bob.headers()),
                InviteFriendsResponse.class
        );
        assertEquals(HttpStatus.OK, validInviteRes.getStatusCode());
        assertEquals(1, validInviteRes.getBody().invitedCount());

        NotificationFeedResponse aliceAfterInvite = restTemplate.exchange(
                "/api/notifications",
                HttpMethod.GET,
                new HttpEntity<>(alice.headers()),
                NotificationFeedResponse.class
        ).getBody();
        assertNotNull(aliceAfterInvite);
        assertTrue(aliceAfterInvite.notifications().stream().anyMatch(n ->
                "TRIP_INVITE".equals(n.type()) && bobRideId.equals(n.rideId())
        ));

        // 6. Unfriend Charlie -> Alice now has 1 friend (Bob)
        ResponseEntity<FriendshipStatusResponse> unfriendRes = restTemplate.exchange(
                "/api/friends/" + charlie.id(),
                HttpMethod.DELETE,
                new HttpEntity<>(alice.headers()),
                FriendshipStatusResponse.class
        );
        assertEquals(HttpStatus.OK, unfriendRes.getStatusCode());
        assertEquals("NONE", unfriendRes.getBody().status());
    }

    @Test
    @Order(14)
    void startAndCompleteRideLifecycleFansOutNotificationsClearsPendingAgreementsAndAutoStartsDueRides() {
        record TestRider(Long id, String username, HttpHeaders headers) {}
        java.util.function.BiFunction<String, String, TestRider> onboard = (handle, displayName) -> {
            String token = "ya29.complete-it-" + handle;
            String sub = "google-complete-it-sub-" + handle;
            when(googleTokenVerifier.verify(null, token))
                    .thenReturn(new GoogleUserInfo(sub, displayName, null));
            GoogleAuthResponse gAuth = restTemplate.postForEntity(
                    "/api/auth/google",
                    new GoogleAuthRequest(null, token),
                    GoogleAuthResponse.class
            ).getBody();
            assertNotNull(gAuth);
            AuthSessionResponse session = restTemplate.postForEntity(
                    "/api/auth/complete-signup",
                    new CompleteSignupRequest(
                            gAuth.onboardingToken(),
                            handle,
                            displayName,
                            null,
                            "Shotgun 650",
                            initialOptionIds
                    ),
                    AuthSessionResponse.class
            ).getBody();
            assertNotNull(session);
            HttpHeaders h = new HttpHeaders();
            h.setBearerAuth(session.token());
            return new TestRider(session.rider().id(), handle, h);
        };

        TestRider host = onboard.apply("host_complete_it", "Host Complete");
        TestRider packMember = onboard.apply("member_complete_it", "Pack Member");

        CreateRideRequest createReq = new CreateRideRequest(
                "Agumbe Sunset & Ridge Expedition",
                "Sunset hairpins and ridge camp.",
                "Bangalore -> Thirthahalli -> Agumbe",
                "touring",
                610,
                "2027-08-12T00:30:00Z",
                12.9716, 77.5946, 13.5027, 75.0903,
                10,
                initialOptionIds,
                List.of(),
                "+919822334455"
        );
        RideDetailResponse created = restTemplate.exchange(
                "/api/rides",
                HttpMethod.POST,
                new HttpEntity<>(createReq, host.headers()),
                RideDetailResponse.class
        ).getBody();
        assertNotNull(created);
        Long rideId = created.ride().id();

        restTemplate.exchange(
                "/api/rides/" + rideId + "/join",
                HttpMethod.POST,
                new HttpEntity<>(packMember.headers()),
                RideDetailResponse.class
        );

        // Non-host rider cannot start or complete the ride (403 Forbidden)
        ResponseEntity<String> forbiddenComplete = restTemplate.exchange(
                "/api/rides/" + rideId + "/complete",
                HttpMethod.POST,
                new HttpEntity<>(new CompleteRideRequest(625, "Tried by non-host"), packMember.headers()),
                String.class
        );
        assertEquals(HttpStatus.FORBIDDEN, forbiddenComplete.getStatusCode());

        // 1. Host starts the ride -> status becomes 'active' and pack member receives TRIP_STARTED notification
        ResponseEntity<RideDetailResponse> startedRes = restTemplate.exchange(
                "/api/rides/" + rideId + "/start",
                HttpMethod.POST,
                new HttpEntity<>(host.headers()),
                RideDetailResponse.class
        );
        assertEquals(HttpStatus.OK, startedRes.getStatusCode());
        assertEquals("active", startedRes.getBody().ride().status());

        // Host edits route mid-ride creating a PENDING TRIP_UPDATED notification
        UpdateRideRequest midRideEdit = new UpdateRideRequest(
                null, null, "Bangalore -> Shimoga -> Agumbe", null, null, null,
                null, null, null, null, null, null, null, "Fuel detour via Shimoga", null, null
        );
        restTemplate.exchange(
                "/api/rides/" + rideId,
                HttpMethod.PUT,
                new HttpEntity<>(midRideEdit, host.headers()),
                RideDetailResponse.class
        );

        NotificationFeedResponse memberBeforeComplete = restTemplate.exchange(
                "/api/notifications",
                HttpMethod.GET,
                new HttpEntity<>(packMember.headers()),
                NotificationFeedResponse.class
        ).getBody();
        assertNotNull(memberBeforeComplete);
        assertEquals(1L, memberBeforeComplete.pendingActionCount());
        assertTrue(memberBeforeComplete.notifications().stream().anyMatch(n -> "TRIP_STARTED".equals(n.type())));

        // 2. Host completes the ride with actual distance + wrap-up note -> status='completed', pendingActionCount=0, TRIP_COMPLETED fanned out
        ResponseEntity<RideDetailResponse> completedRes = restTemplate.exchange(
                "/api/rides/" + rideId + "/complete",
                HttpMethod.POST,
                new HttpEntity<>(
                        new CompleteRideRequest(642, "Awesome monsoon grip — everyone home safe!"),
                        host.headers()
                ),
                RideDetailResponse.class
        );
        assertEquals(HttpStatus.OK, completedRes.getStatusCode());
        assertEquals("completed", completedRes.getBody().ride().status());
        assertEquals(642, completedRes.getBody().ride().distanceKm());

        NotificationFeedResponse memberAfterComplete = restTemplate.exchange(
                "/api/notifications",
                HttpMethod.GET,
                new HttpEntity<>(packMember.headers()),
                NotificationFeedResponse.class
        ).getBody();
        assertNotNull(memberAfterComplete);
        assertEquals(0L, memberAfterComplete.pendingActionCount());
        assertTrue(memberAfterComplete.notifications().stream().anyMatch(n ->
                "TRIP_COMPLETED".equals(n.type())
                        && n.message().contains("642 km logged")
                        && n.message().contains("Awesome monsoon grip")
        ));

        // 3. Scheduled auto-start waits for 30-min post-rollout grace window (start_time + 30m <= now())
        CreateRideRequest dueRideReq = new CreateRideRequest(
                "Dawn Auto-Start Nandi Run",
                "Auto-activates 30 mins after start time.",
                "Bangalore -> Nandi Hills",
                "chill",
                130,
                "2027-09-01T00:30:00Z",
                12.9716, 77.5946, 13.3702, 77.6835,
                8,
                initialOptionIds,
                List.of(),
                null
        );
        Long dueRideId = restTemplate.exchange(
                "/api/rides",
                HttpMethod.POST,
                new HttpEntity<>(dueRideReq, host.headers()),
                RideDetailResponse.class
        ).getBody().ride().id();

        // Within 30m grace window (15 mins after start_time): must remain 'planned'
        jdbcTemplate.update(
                "update public.rides set start_time = now() - interval '15 minutes' where id = ?",
                dueRideId
        );
        lifecycleScheduler.autoStartDueRides();
        RideDetailResponse stillPlanned = restTemplate.getForEntity(
                "/api/rides/" + dueRideId,
                RideDetailResponse.class
        ).getBody();
        assertNotNull(stillPlanned);
        assertEquals("planned", stillPlanned.ride().status());

        // Past 30m grace window (35 mins after start_time): auto-transitions to 'active'
        jdbcTemplate.update(
                "update public.rides set start_time = now() - interval '35 minutes' where id = ?",
                dueRideId
        );
        int activatedCount = lifecycleScheduler.autoStartDueRides();
        assertTrue(activatedCount >= 1);

        RideDetailResponse dueAfterAutoStart = restTemplate.getForEntity(
                "/api/rides/" + dueRideId,
                RideDetailResponse.class
        ).getBody();
        assertNotNull(dueAfterAutoStart);
        assertEquals("active", dueAfterAutoStart.ride().status());
    }
}
