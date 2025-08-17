package de.hsos.vs.grouptime.handler;

import de.hsos.vs.grouptime.model.Vote;
import de.hsos.vs.grouptime.repository.VoteRepository;
import org.json.JSONArray;
import org.json.JSONObject;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class WebSocketHandler extends TextWebSocketHandler {

    // (optional) globale Liste – nicht mehr für Broadcasts verwendet
    private final Set<WebSocketSession> sessions = ConcurrentHashMap.newKeySet();

    // NEU: pro Poll die verbundenen Sessions
    private final Map<UUID, Set<WebSocketSession>> pollSessions = new ConcurrentHashMap<>();

    private final VoteRepository voteRepository;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public WebSocketHandler(VoteRepository voteRepository) {
        this.voteRepository = voteRepository;
    }

    // ===== Session-Registrierung / -Pflege ===================================

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        sessions.add(session);

        // pollId bereits beim Connect aus der Query binden (idealer Weg)
        UUID pollIdFromQuery = extractPollIdFromQuery(session);
        if (pollIdFromQuery != null) {
            session.getAttributes().put("pollId", pollIdFromQuery);
            registerSessionForPoll(pollIdFromQuery, session);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessions.remove(session);

        UUID pollId = getPollIdFromSession(session);
        if (pollId != null) {
            Set<WebSocketSession> set = pollSessions.get(pollId);
            if (set != null) {
                set.remove(session);
                if (set.isEmpty()) {
                    pollSessions.remove(pollId);
                }
            }
        }
    }

    private void registerSessionForPoll(UUID pollId, WebSocketSession session) {
        pollSessions.computeIfAbsent(pollId, k -> ConcurrentHashMap.newKeySet()).add(session);
    }

    private Set<WebSocketSession> sessionsFor(UUID pollId) {
        return pollSessions.getOrDefault(pollId, Collections.emptySet());
    }

    private UUID extractPollIdFromQuery(WebSocketSession session) {
        try {
            if (session.getUri() == null) return null;
            String query = session.getUri().getQuery();
            if (query == null) return null;
            for (String part : query.split("&")) {
                String[] kv = part.split("=", 2);
                if (kv.length == 2 && "pollId".equals(kv[0])) {
                    return UUID.fromString(kv[1]);
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    private UUID getPollIdFromSession(WebSocketSession session) {
        Object attr = session.getAttributes().get("pollId");
        if (attr instanceof UUID u) return u;
        if (attr instanceof String s) {
            try { return UUID.fromString(s); } catch (Exception ignored) {}
        }
        return null;
    }

    /**
     * Fallback: Falls die Session noch keiner pollId zugeordnet ist,
     * versuche aus dem eingehenden Message-Payload (obj.pollId) zu binden.
     */
    private UUID ensurePollBinding(WebSocketSession session, JSONObject obj) {
        UUID pollId = getPollIdFromSession(session);
        if (pollId != null) return pollId;

        if (obj.has("pollId")) {
            try {
                pollId = UUID.fromString(obj.getString("pollId"));
                session.getAttributes().put("pollId", pollId);
                registerSessionForPoll(pollId, session);
                return pollId;
            } catch (Exception ignored) {}
        }
        return null;
    }

    // ===== Message Handling ===================================================

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        JSONObject obj = new JSONObject(message.getPayload());
        String type = obj.optString("type", "VOTE");

        // Sicherstellen, dass die Session einer pollId zugeordnet ist
        ensurePollBinding(session, obj);

        switch (type) {
            case "UNLOCK" -> handleUnlock(session, obj);
            case "VOTE"   -> handleVote(session, obj);
            default       -> handleVote(session, obj);
        }
    }

    private void handleVote(WebSocketSession session, JSONObject obj) throws Exception {
        UUID pollId = UUID.fromString(obj.getString("pollId"));

        // Auswahl lesen
        List<UUID> incoming = new ArrayList<>();
        if (obj.has("selectedOptionIds") && !obj.isNull("selectedOptionIds")) {
            JSONArray arr = obj.getJSONArray("selectedOptionIds");
            for (int i = 0; i < arr.length(); i++) {
                incoming.add(UUID.fromString(arr.getString(i)));
            }
        }

        // User aus Session
        UUID userId = null;
        Object u = session.getAttributes().get("uuid");
        if (u instanceof UUID uu) userId = uu;
        else if (u instanceof String us) {
            try { userId = UUID.fromString(us); } catch (Exception ignored) {}
        }

        // Eingaben
        String plainPw = obj.optString("password", "").trim();
        if (plainPw.isEmpty()) plainPw = null;
        String clientName = obj.optString("username", null);
        if (clientName != null && clientName.isBlank()) clientName = null;
        boolean isAuth = obj.optBoolean("auth", false); // eingeloggte Clients senden auth:true

        // ==== Stimme finden (sicher) ====
        Vote vote;
        if (userId != null) {
            // Eingeloggt: immer per (userId, pollId)
            vote = voteRepository.findByUserIdAndPollId(userId, pollId).orElseGet(Vote::new);

        } else if (plainPw != null) {
            // Gast-Update: nur per Passwort
            final String pw = plainPw;
            vote = voteRepository.getAllByPollId(pollId).stream()
                    .filter(v -> v.getPasswordHash() != null && encoder.matches(pw, v.getPasswordHash()))
                    .findFirst()
                    .orElse(null);

            if (vote == null) {
                JSONObject err = new JSONObject()
                        .put("type", "VOTE_FAIL")
                        .put("reason", "invalid_password");
                if (session.isOpen()) session.sendMessage(new TextMessage(err.toString()));
                return;
            }
        } else {
            // Gast ohne Passwort: IMMER NEU anlegen (nie per Name suchen!)
            vote = null;
        }

        boolean isNew = (vote == null);
        if (isNew) vote = new Vote();

        // Pflichtfelder
        vote.setPollId(pollId);
        vote.setVotedAt(LocalDateTime.now());

        // Eingeloggt: userId setzen, und nur beim NEU-Anlegen den Namen übernehmen
        if (userId != null) {
            vote.setUserId(userId);
            if ((isNew || vote.getUsername() == null || vote.getUsername().isBlank()) && clientName != null) {
                vote.setUsername(clientName);
            }
        } else if (isNew && clientName != null) {
            // Neuer Gast mit angegebenem Namen
            vote.setUsername(clientName);
        }

        // Auswahl setzen (ElementCollection sauber)
        if (vote.getSelectedOptionIds() == null) vote.setSelectedOptionIds(new ArrayList<>());
        vote.getSelectedOptionIds().clear();
        vote.getSelectedOptionIds().addAll(incoming);

        // OTP nur für GÄSTE und nur BEI NEU
        if (isNew && userId == null) {
            String otp = generateOtp();
            vote.setPasswordHash(encoder.encode(otp));

            // Falls noch kein Name gesetzt ist, Alias vergeben
            if (vote.getUsername() == null || vote.getUsername().isBlank()) {
                String alias = "Gast-" + otp.substring(otp.length() - 4);
                vote.setUsername(alias);
            }

            // OTP nur an den Absender schicken (privat)
            sendPasswordIssued(session, pollId, vote.getUsername(), otp);
        }

        voteRepository.save(vote);

        // Broadcast IMMER aus der gespeicherten Stimme – ABER nur an Clients dieser pollId
        JSONObject broadcast = new JSONObject();
        broadcast.put("type", "VOTE");
        broadcast.put("pollId", pollId.toString());
        broadcast.put("voteId", vote.getId().toString());
        broadcast.put("username", vote.getUsername());
        JSONArray outIds = new JSONArray();
        for (UUID id : vote.getSelectedOptionIds()) outIds.put(id.toString());
        broadcast.put("selectedOptionIds", outIds);

        TextMessage out = new TextMessage(broadcast.toString());
        for (WebSocketSession s : sessionsFor(pollId)) {
            if (s.isOpen()) s.sendMessage(out);
        }
    }

    private void handleUnlock(WebSocketSession session, JSONObject obj) throws Exception {
        UUID pollId = UUID.fromString(obj.getString("pollId"));
        String password = obj.optString("password", "").trim();
        if (password.isEmpty()) {
            sendUnlockFail(session, "missing_password");
            return;
        }

        Optional<Vote> match = voteRepository.getAllByPollId(pollId).stream()
                .filter(v -> v.getPasswordHash() != null && encoder.matches(password, v.getPasswordHash()))
                .findFirst();

        if (match.isEmpty()) {
            sendUnlockFail(session, "invalid_credentials");
            return;
        }

        Vote vote = match.get();

        JSONObject ok = new JSONObject();
        ok.put("type", "UNLOCK_OK");
        ok.put("pollId", pollId.toString());
        ok.put("voteId", vote.getId().toString());
        ok.put("username", vote.getUsername());
        JSONArray sel = new JSONArray();
        if (vote.getSelectedOptionIds() != null) {
            for (UUID id : vote.getSelectedOptionIds()) sel.put(id.toString());
        }
        ok.put("selectedOptionIds", sel);

        // Antwort nur an den Absender (kein Broadcast)
        if (session.isOpen()) session.sendMessage(new TextMessage(ok.toString()));
    }

    private void sendPasswordIssued(WebSocketSession session, UUID pollId, String username, String otp) throws Exception {
        if (session == null || !session.isOpen()) return;
        JSONObject otpMsg = new JSONObject();
        otpMsg.put("type", "PASSWORD_ISSUED");
        otpMsg.put("pollId", pollId.toString());
        otpMsg.put("username", username);
        otpMsg.put("oneTimePassword", otp);
        session.sendMessage(new TextMessage(otpMsg.toString()));
    }

    private void sendUnlockFail(WebSocketSession session, String reason) throws Exception {
        if (session == null || !session.isOpen()) return;
        JSONObject fail = new JSONObject();
        fail.put("type", "UNLOCK_FAIL");
        fail.put("reason", reason);
        session.sendMessage(new TextMessage(fail.toString()));
    }

    private String generateOtp() {
        final String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        StringBuilder sb = new StringBuilder(6);
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        for (int i = 0; i < 6; i++) sb.append(chars.charAt(rnd.nextInt(chars.length())));
        return sb.toString();
    }
}