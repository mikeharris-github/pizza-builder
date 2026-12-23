package com.mikeharris.pizzabuilder;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

// SERVICE LAYER: decides whether someone can have a production key.
// This is simulated KYC (know your customer). In a real product, a verification
// company would check the details. Here, the fake number's last four digits decide.
@Service
public class VerificationService {

    static final int MAX_TRIES = 3;

    private final VerificationStore verifications;

    public VerificationService(VerificationStore verifications) {
        this.verifications = verifications;
    }

    public Verification submit(String email, VerificationRequest request) {
        VerificationStore.Saved saved = verifications.find(email)
                .orElse(new VerificationStore.Saved("not_started", 0));

        // Approved and rejected are final, so there's nothing left to decide.
        if (saved.status().equals("approved") || saved.status().equals("rejected")) {
            throw new ApiException(HttpStatus.CONFLICT, new ApiError(
                    "already_decided", "You already have a result: " + saved.status() + ".", null,
                    "To try the demo again, sign up with a different made-up email."));
        }

        // A form with a mistake we can spot right away doesn't use up a try.
        checkFilledIn(request.name(), "name", "full name");
        checkFilledIn(request.birthDate(), "birthDate", "date of birth");
        checkFilledIn(request.address(), "address", "home address");
        checkFilledIn(request.idNumber(), "idNumber", "fake Social Security number");

        int tries = saved.tries() + 1;
        String status = decide(request.idNumber());
        // "Needs info" is a pause, not a rejection, until the tries run out.
        if (status.equals("needs_info") && tries >= MAX_TRIES) {
            status = "rejected";
        }
        verifications.save(email, status, tries);
        return new Verification(status, status.equals("needs_info") ? MAX_TRIES - tries : 0);
    }

    // The stand-in for a real identity check.
    private String decide(String idNumber) {
        String digits = idNumber.replaceAll("[\\s-]", "");  // 000-12-0000 and 000120000 are the same
        // Real Social Security numbers never start with 000, so this turns real ones away.
        if (digits.matches("000\\d{6}")) {
            switch (digits.substring(5)) {
                case "0000": return "approved";
                case "2222": return "needs_info";
                case "1111": return "rejected";
                default: break;
            }
        }
        // The message never repeats the number, in case it was a real one.
        throw new ApiException(HttpStatus.BAD_REQUEST, new ApiError(
                "not_a_demo_number", "That isn't one of the demo's made-up numbers.", "idNumber",
                "Use 000-12-0000, 000-12-2222 or 000-12-1111. Never enter a real one."));
    }

    private void checkFilledIn(String answer, String field, String label) {
        if (answer == null || answer.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, new ApiError(
                    "missing_answer", "Your " + label + " is missing.", field, "Fill it in and submit again."));
        }
    }
}
