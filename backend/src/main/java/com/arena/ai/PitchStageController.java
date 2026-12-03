package com.arena.ai;

import com.arena.common.dto.PitchDTO;
import com.arena.common.dto.TurnEventDTO;
import com.arena.common.dto.VoteTallyDTO;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class PitchStageController {

    public record ReplyRequest(String message) {}

    public record VoteRequest(String choice, String voterId) {}

    private final PdfExtractionService pdf;
    private final StageStreamService stage;

    public PitchStageController(PdfExtractionService pdf, StageStreamService stage) {
        this.pdf = pdf;
        this.stage = stage;
    }

    /** PDF upload: returns extracted (editable) fields with a new pitch id. */
    @PostMapping(path = "/pitches", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public PitchDTO createFromPdf(@RequestParam("file") MultipartFile file) {
        return stage.createPitch(pdf.extract(file));
    }

    /** Manual JSON creation. */
    @PostMapping(path = "/pitches", consumes = MediaType.APPLICATION_JSON_VALUE)
    public PitchDTO createFromJson(@RequestBody PitchDTO body) {
        if (body.companyName() == null || body.companyName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "companyName is required");
        }
        return stage.createPitch(body);
    }

    /** Save edits made to the extracted fields before the session starts. */
    @PutMapping("/pitches/{id}")
    public PitchDTO update(@PathVariable Long id, @RequestBody PitchDTO body) {
        return stage.updatePitch(id, body);
    }

    @GetMapping("/pitches/{id}")
    public PitchDTO get(@PathVariable Long id) {
        return stage.getPitch(id);
    }

    @GetMapping("/pitches/{id}/turns")
    public List<TurnEventDTO> turns(@PathVariable Long id) {
        return stage.getTurns(id);
    }

    @GetMapping(path = "/pitches/{id}/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@PathVariable Long id) {
        return stage.subscribe(id);
    }

    /** Founder answers; the next investor turn runs in the background and arrives over SSE. */
    @PostMapping("/pitches/{id}/reply")
    public ResponseEntity<TurnEventDTO> reply(@PathVariable Long id, @RequestBody ReplyRequest body) {
        return ResponseEntity.accepted().body(stage.founderReply(id, body.message()));
    }

    /** Host button: trigger the next investor turn without a founder reply. */
    @PostMapping("/pitches/{id}/next-turn")
    public ResponseEntity<Void> nextTurn(@PathVariable Long id) {
        stage.triggerTurn(id, null);
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/pitches/{id}/vote")
    public VoteTallyDTO vote(@PathVariable Long id, @RequestBody VoteRequest body) {
        return stage.vote(id, body.choice(), body.voterId());
    }

    @GetMapping("/pitches/{id}/votes")
    public VoteTallyDTO votes(@PathVariable Long id) {
        return stage.getVotes(id);
    }

    /** Host button: end the pitch (broadcasts "end" so the UI can open the scorecard). */
    @PostMapping("/pitches/{id}/end")
    public ResponseEntity<Void> end(@PathVariable Long id) {
        stage.endPitch(id);
        return ResponseEntity.noContent().build();
    }
}
