package com.amex.prep.transactionservice.service;

import com.amex.prep.transactionservice.dto.EvidenceFile;
import com.amex.prep.transactionservice.dto.EvidenceInfo;
import com.amex.prep.transactionservice.dto.EvidenceRequest;
import com.amex.prep.transactionservice.exception.ApiException;
import com.amex.prep.transactionservice.exception.TransactionNotFoundException;
import com.amex.prep.transactionservice.model.AppUser;
import com.amex.prep.transactionservice.model.Evidence;
import com.amex.prep.transactionservice.model.Transaction;
import com.amex.prep.transactionservice.repository.AppUserRepository;
import com.amex.prep.transactionservice.repository.EvidenceRepository;
import com.amex.prep.transactionservice.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Locale;

/** Case assignment and evidence files. Evidence cannot be changed or deleted. */
@Service
@RequiredArgsConstructor
public class CaseService {

    static final int MAX_BYTES = 2 * 1024 * 1024;
    private static final int MAX_FILES = 5;

    private final TransactionRepository transactions;
    private final EvidenceRepository evidence;
    private final AppUserRepository users;
    private final AuditService audit;

    @Transactional
    public Transaction assign(String id, String username, String actor) {
        String assignee = username == null || username.isBlank() ? null : username.trim();
        if (assignee != null && users.findById(assignee).filter(AppUser::isEnabled).isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "No active user called " + assignee);
        }
        if (transactions.assign(id, assignee) == 0) {
            throw new TransactionNotFoundException(id);
        }
        audit.record(actor, "CASE_ASSIGNED", id, assignee == null ? "unassigned" : assignee);
        return transactions.findById(id).orElseThrow(() -> new TransactionNotFoundException(id));
    }

    public List<EvidenceInfo> list(String id) {
        requireCase(id);
        return evidence.info(id);
    }

    @Transactional
    public EvidenceInfo upload(String id, EvidenceRequest request, String actor) {
        requireCase(id);
        if (evidence.countByTransactionId(id) >= MAX_FILES) {
            throw new ApiException(HttpStatus.CONFLICT, "A case can hold at most " + MAX_FILES + " files");
        }
        // Keep only the name itself, with no folders or unusual characters.
        String name = request.getFileName().replaceAll(".*[/\\\\]", "").replaceAll("[^A-Za-z0-9._ -]", "_");
        byte[] content;
        try {
            content = Base64.getDecoder().decode(request.getContentBase64());
        } catch (IllegalArgumentException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "The file could not be read");
        }
        if (content.length == 0 || content.length > MAX_BYTES) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "File must be between 1 byte and 2 MB");
        }
        Evidence saved = evidence.save(new Evidence(null, id, name, contentType(name, content),
                content.length, content, actor, Instant.now()));
        audit.record(actor, "EVIDENCE_ADDED", id, name);
        return new EvidenceInfo(saved.getId(), name, saved.getContentType(), content.length,
                actor, saved.getUploadedAt());
    }

    public EvidenceFile download(String id, Long evidenceId) {
        Evidence file = evidence.findByIdAndTransactionId(evidenceId, id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "File not found"));
        return new EvidenceFile(file.getFileName(), file.getContentType(),
                Base64.getEncoder().encodeToString(file.getContent()));
    }

    /** Allows a few document types and checks that the first bytes agree with the extension. */
    static String contentType(String name, byte[] content) {
        String lower = name.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".pdf") && startsWith(content, '%', 'P', 'D', 'F')) {
            return "application/pdf";
        }
        if (lower.endsWith(".png") && startsWith(content, 0x89, 'P', 'N', 'G')) {
            return "image/png";
        }
        if ((lower.endsWith(".jpg") || lower.endsWith(".jpeg")) && startsWith(content, 0xFF, 0xD8, 0xFF)) {
            return "image/jpeg";
        }
        if ((lower.endsWith(".txt") || lower.endsWith(".csv")) && isText(content)) {
            return "text/plain";
        }
        throw new ApiException(HttpStatus.BAD_REQUEST, "Only PDF, PNG, JPG, TXT and CSV files are accepted");
    }

    private static boolean startsWith(byte[] content, int... prefix) {
        if (content.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (content[i] != (byte) prefix[i]) {
                return false;
            }
        }
        return true;
    }

    private static boolean isText(byte[] content) {
        byte[] sample = Arrays.copyOf(content, Math.min(content.length, 4096));
        for (byte b : sample) {
            if (b == 0) {
                return false;
            }
        }
        return true;
    }

    private void requireCase(String id) {
        if (!transactions.existsById(id)) {
            throw new TransactionNotFoundException(id);
        }
    }
}
