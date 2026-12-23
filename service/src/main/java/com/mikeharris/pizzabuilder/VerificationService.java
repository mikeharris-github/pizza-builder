package com.mikeharris.pizzabuilder;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

// SERVICE LAYER: decides whether someone can have a production key.
// This is simulated KYC (know your customer) for a person, and KYB (know your business)
// for a company: is the business real, and who's behind it? The owner gets the same check
// as an individual. In a real product, a verification company would check the details.
// Here, the last four digits of the fake numbers decide.
@Service
public class VerificationService {

    static final int MAX_TRIES = 3;

    private static final String TAX_ID = "taxId";
    private static final String ID_NUMBER = "idNumber";
    private static final VerificationStore.Saved NOT_STARTED =
            new VerificationStore.Saved("not_started", 0, "individual", List.of());

    private final VerificationStore verifications;
    private final ApiKeyStore apiKeys;

    public VerificationService(VerificationStore verifications, ApiKeyStore apiKeys) {
        this.verifications = verifications;
        this.apiKeys = apiKeys;
    }

    // Where does this person stand right now? The page asks this when it opens.
    public Verification current(String email) {
        return toVerification(verifications.find(email).orElse(NOT_STARTED));
    }

    // Demo only: clears the result, and any production keys it unlocked, so you can try every outcome with one email.
    // A real product would never let people erase a real decision.
    public void startOver(String email) {
        apiKeys.deleteProductionKeys(email);
        verifications.delete(email);
    }

    public Verification submit(String email, VerificationRequest request) {
        VerificationStore.Saved saved = verifications.find(email).orElse(NOT_STARTED);

        // Approved and rejected are final, so there's nothing left to decide.
        if (saved.status().equals("approved") || saved.status().equals("rejected")) {
            throw new ApiException(HttpStatus.CONFLICT, new ApiError(
                    "already_decided", "You already have a result: " + saved.status() + ".", null,
                    "Reload the page to see it. To try the demo again, choose Start over."));
        }

        // First time: check everything. If we asked for a fix, we already accepted the rest,
        // so check only the numbers we asked about.
        String accountType;
        List<String> toCheck;
        if (saved.status().equals("needs_info")) {
            accountType = saved.accountType();
            toCheck = saved.needs();
        } else {
            accountType = checkAccountType(request.accountType());
            toCheck = accountType.equals("business") ? List.of(TAX_ID, ID_NUMBER) : List.of(ID_NUMBER);
            checkAnswers(request, accountType);
        }

        // Look at every number before using up a try, so a typo we can spot right away is free.
        List<String> results = new ArrayList<>();
        List<String> needs = new ArrayList<>();
        for (String number : toCheck) {
            String result = number.equals(TAX_ID) ? decideTaxId(request.taxId()) : decideIdNumber(request.idNumber());
            results.add(result);
            if (result.equals("needs_info")) {
                needs.add(number);
            }
        }

        // One decision: every check has to pass, and one rejection rejects the whole thing.
        int tries = saved.tries() + 1;
        String status;
        if (results.contains("rejected")) {
            status = "rejected";
        } else if (needs.isEmpty()) {
            status = "approved";
        } else {
            // "Needs info" is a pause, not a rejection, until the tries run out.
            status = tries >= MAX_TRIES ? "rejected" : "needs_info";
        }

        VerificationStore.Saved result = new VerificationStore.Saved(
                status, tries, accountType, status.equals("needs_info") ? needs : List.of());
        verifications.save(email, result);
        return toVerification(result);
    }

    // Approved and rejected are final, so they have no tries left.
    private Verification toVerification(VerificationStore.Saved saved) {
        boolean canTry = saved.status().equals("not_started") || saved.status().equals("needs_info");
        return new Verification(saved.status(), canTry ? MAX_TRIES - saved.tries() : 0,
                saved.accountType(), saved.needs());
    }

    // The stand-in for checking a person. Real Social Security numbers never start with 000,
    // so this turns real ones away.
    private String decideIdNumber(String idNumber) {
        checkFilledIn(idNumber, ID_NUMBER, "fake Social Security number");
        return decide(idNumber, "000\\d{6}", ID_NUMBER, "Use 000-12-0000, 000-12-2222 or 000-12-1111.");
    }

    // The stand-in for checking a business. Real tax IDs (EINs) never start with 00.
    private String decideTaxId(String taxId) {
        checkFilledIn(taxId, TAX_ID, "fake tax ID");
        return decide(taxId, "00\\d{7}", TAX_ID, "Use 00-0120000, 00-0122222 or 00-0121111.");
    }

    // The last four digits pick the result.
    private String decide(String number, String madeUpPattern, String field, String examples) {
        String digits = number.replaceAll("[\\s-]", "");  // 000-12-0000 and 000120000 are the same
        if (digits.matches(madeUpPattern)) {
            switch (digits.substring(5)) {
                case "0000": return "approved";
                case "2222": return "needs_info";
                case "1111": return "rejected";
                default: break;
            }
        }
        // The message never repeats the number, in case it was a real one.
        throw new ApiException(HttpStatus.BAD_REQUEST, new ApiError(
                "not_a_demo_number", "That isn't one of the demo's made-up numbers.", field,
                examples + " Never enter a real one."));
    }

    private String checkAccountType(String accountType) {
        if ("individual".equals(accountType) || "business".equals(accountType)) {
            return accountType;
        }
        throw new ApiException(HttpStatus.BAD_REQUEST, new ApiError(
                "unknown_account_type", "We need to know who will use this key.", "accountType",
                "Choose individual or business."));
    }

    private void checkAnswers(VerificationRequest request, String accountType) {
        if (accountType.equals("business")) {
            checkFilledIn(request.businessName(), "businessName", "business name");
            checkFilledIn(request.businessAddress(), "businessAddress", "business address");
            checkFilledIn(request.role(), "role", "role at the business");
        }
        checkFilledIn(request.name(), "name", "full name");
        checkFilledIn(request.birthDate(), "birthDate", "date of birth");
        checkFilledIn(request.address(), "address", "home address");
    }

    private void checkFilledIn(String answer, String field, String label) {
        if (answer == null || answer.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, new ApiError(
                    "missing_answer", "The " + label + " is missing.", field, "Fill it in and submit again."));
        }
    }
}
