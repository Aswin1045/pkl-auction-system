package com.pklauction.controller;

import com.pklauction.dto.RoomDtos;
import com.pklauction.service.RoomService;
import com.pklauction.service.TeamEvaluationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {

    private final RoomService roomService;
    private final TeamEvaluationService evaluationService;

    public RoomController(RoomService roomService, TeamEvaluationService evaluationService) {
        this.roomService = roomService;
        this.evaluationService = evaluationService;
    }

    @GetMapping("/public")
    public List<RoomDtos.RoomPreviewDto> listPublic() {
        return roomService.listPublicRooms();
    }

    @GetMapping("/mine")
    public List<RoomDtos.RoomPreviewDto> listMine(Authentication auth) {
        return roomService.listMyRooms(auth.getName());
    }

    @GetMapping("/code/{code}")
    public RoomDtos.RoomPreviewDto preview(@PathVariable String code) {
        return roomService.previewRoom(code);
    }

    @GetMapping("/{code}")
    public RoomDtos.RoomStateDto getState(@PathVariable String code) {
        return roomService.getRoomState(code);
    }

    @GetMapping("/{code}/evaluation")
    public RoomDtos.RoomEvaluationResponse evaluate(
        @PathVariable String code,
        @RequestParam(required = false) Double qualityWeight,
        @RequestParam(required = false) Double raiderWeight,
        @RequestParam(required = false) Double defenderWeight,
        @RequestParam(required = false) Double balanceWeight,
        @RequestParam(required = false) Double budgetWeight
    ) {
        return evaluationService.evaluateRoom(
            code, qualityWeight, raiderWeight, defenderWeight, balanceWeight, budgetWeight
        );
    }

    @PostMapping("/quick-create")
    @ResponseStatus(HttpStatus.CREATED)
    public RoomDtos.AuthRoomSessionResponse quickCreate(
        @Valid @RequestBody RoomDtos.CreateRoomRequest req,
        Authentication auth
    ) {
        return roomService.createRoomWithOptionalGuest(req, auth != null ? auth.getName() : null);
    }

    @PostMapping("/{code}/quick-join")
    public RoomDtos.AuthRoomSessionResponse quickJoin(
        @PathVariable String code,
        @RequestBody(required = false) RoomDtos.JoinRoomRequest req,
        Authentication auth
    ) {
        return roomService.joinRoomWithOptionalGuest(code, req, auth != null ? auth.getName() : null);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RoomDtos.RoomStateDto create(
        @Valid @RequestBody RoomDtos.CreateRoomRequest req,
        Authentication auth
    ) {
        return roomService.createRoom(req, auth.getName());
    }

    @PostMapping("/{code}/join")
    public RoomDtos.RoomStateDto join(@PathVariable String code, Authentication auth) {
        return roomService.joinRoom(code, auth.getName());
    }

    @PostMapping("/{code}/reconnect")
    public RoomDtos.RoomStateDto reconnect(@PathVariable String code, Authentication auth) {
        return roomService.reconnect(code, auth.getName());
    }

    @PostMapping("/{code}/leave")
    public RoomDtos.RoomStateDto leave(@PathVariable String code, Authentication auth) {
        return roomService.leaveRoom(code, auth.getName());
    }

    @PostMapping("/{code}/team")
    public RoomDtos.RoomStateDto selectTeam(
        @PathVariable String code,
        @Valid @RequestBody RoomDtos.SelectTeamRequest req,
        Authentication auth
    ) {
        return roomService.selectTeam(code, req.teamId(), auth.getName());
    }

    @PostMapping("/{code}/ready")
    public RoomDtos.RoomStateDto toggleReady(
        @PathVariable String code,
        @Valid @RequestBody RoomDtos.ToggleReadyRequest req,
        Authentication auth
    ) {
        return roomService.toggleReady(code, req.ready(), auth.getName());
    }

    @PostMapping("/{code}/kick/{participantId}")
    public RoomDtos.RoomStateDto kick(
        @PathVariable String code,
        @PathVariable Long participantId,
        Authentication auth
    ) {
        return roomService.kickParticipant(code, participantId, auth.getName());
    }

    @PostMapping("/{code}/start")
    public RoomDtos.RoomStateDto start(@PathVariable String code, Authentication auth) {
        return roomService.startRoom(code, auth.getName());
    }

    @PostMapping("/{code}/pause")
    public RoomDtos.RoomStateDto pause(@PathVariable String code, Authentication auth) {
        return roomService.pauseRoom(code, auth.getName());
    }

    @PostMapping("/{code}/resume")
    public RoomDtos.RoomStateDto resume(@PathVariable String code, Authentication auth) {
        return roomService.resumeRoom(code, auth.getName());
    }

    @PostMapping("/{code}/skip")
    public RoomDtos.RoomStateDto skip(@PathVariable String code, Authentication auth) {
        return roomService.skipCurrentPlayer(code, auth.getName());
    }

    @PostMapping("/{code}/next-player")
    public RoomDtos.RoomStateDto nextPlayer(@PathVariable String code, Authentication auth) {
        return roomService.nextPlayer(code, auth.getName());
    }

    @PostMapping("/{code}/sell")
    public RoomDtos.RoomStateDto sell(@PathVariable String code, Authentication auth) {
        return roomService.declareSold(code, auth.getName());
    }

    @PostMapping("/{code}/unsold")
    public RoomDtos.RoomStateDto unsold(@PathVariable String code, Authentication auth) {
        return roomService.declareUnsold(code, auth.getName());
    }

    @PutMapping("/{code}/timer")
    public RoomDtos.RoomStateDto updateTimer(
        @PathVariable String code,
        @RequestBody java.util.Map<String, Object> body,
        Authentication auth
    ) {
        int seconds = Integer.parseInt(String.valueOf(body.get("timerSeconds")));
        return roomService.updateTimer(code, seconds, auth.getName());
    }

    @PostMapping("/{code}/reset-timer")
    public RoomDtos.RoomStateDto resetTimer(@PathVariable String code, Authentication auth) {
        return roomService.resetLotTimer(code, auth.getName());
    }

    @GetMapping("/{code}/squad-validation")
    public List<com.pklauction.config.SquadRulesConfig.SquadValidationResult> squadValidation(@PathVariable String code) {
        return roomService.getSquadValidationReport(code);
    }

    @PostMapping("/{code}/end")
    public RoomDtos.RoomStateDto end(
        @PathVariable String code,
        @RequestParam(defaultValue = "false") boolean force,
        Authentication auth
    ) {
        return roomService.endRoom(code, auth.getName(), force);
    }

    @PostMapping("/{code}/bids")
    public RoomDtos.RoomStateDto placeBid(
        @PathVariable String code,
        @Valid @RequestBody RoomDtos.RoomBidRequest req,
        Authentication auth
    ) {
        return roomService.placeBid(code, req, auth.getName());
    }

    @PostMapping("/{code}/chat")
    public RoomDtos.ChatMessageDto chat(
        @PathVariable String code,
        @Valid @RequestBody RoomDtos.ChatMessageRequest req,
        Authentication auth
    ) {
        return roomService.sendChat(code, req.content(), auth.getName());
    }
}

