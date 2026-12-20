# Combined UML Audit Report (`combined-uml.puml`)

This report compares `combined-uml.puml` against the Java backend implementation (`backend/src/main/java/com/example/nonprofit/`), checking class definitions, fields, methods, multiplicities, and UML relationship notation.

> **Context:** Because the MVC layer (controllers, services, and repositories) is intentionally abstracted into the `MVC <<Architecture>>` block and domain models are used as conceptual anchors for some patterns, findings are separated into:
> 1. **Outright Wrong (Must Fix)** — factual code mismatches, wrong UML arrow notation, wrong multiplicities, or self-contradictions.
> 2. **Acceptable Due to Intentional MVC Abstraction (Can Pass)** — simplifications that are valid under the abstracted MVC design.
> 3. **Optional / Minor Polish** — extra consistency improvements.

---

## 1. Outright Wrong (Must Fix)

### A. Wrong Signatures & Missing Interface Methods

1. **Wrong return type on `EventRegistrationFacade.cancelRegistration`** (`combined-uml.puml:548`)
   - **UML:** `+ cancelRegistration(registrationId: Long): void`
   - **Code** (`event_facade/EventRegistrationFacade.java:68`): returns `EventRegistrationResponse`, **not** `void`.

2. **Missing 2 methods on `EventRegistrationOperations`** (`combined-uml.puml:799-806`)
   - **Code** (`access_proxy/EventRegistrationOperations.java:13-14`) also declares:
     - `+ confirm(id: Long): EventRegistrationResponse`
     - `+ cancel(id: Long): EventRegistrationResponse`

---

### B. Wrong UML Arrow Symbols / Notation

3. **Wrong arrow type on Virtual Proxy creation links** (`combined-uml.puml:718-719`)
   - **Current:**
     - `DonationReportProxy --> RealDonationReport : creates lazily`
     - `AttendanceReportProxy --> RealAttendanceReport : creates lazily`
   - **Problem:** A solid association arrow (`-->`) means the proxy stores a field of type `Real*Report`. In code (`DonationReportProxy.java:18`, `AttendanceReportProxy.java:22`), neither proxy holds that field — they only instantiate `new Real*Report(...)` locally inside `loadRealReport()` and return it as `AdminReport`.
   - **Fix:** Use a dashed dependency arrow **`..>`** (consistent with `ReceiptDocumentFactory ..> ReceiptDocument : creates`).

4. **Aggregation instead of Composition on `LazyAdminReportProxy`** (`combined-uml.puml:715`)
   - **Current:** `LazyAdminReportProxy o-- "0..1" AdminReport : realReport (lazy)`
   - **Problem:** `realReport` is never injected from outside (`LazyAdminReportProxy.java:10, 38-49`); it is exclusively created and replaced by the proxy itself.
   - **Fix:** Change aggregation `o--` to composition **`*-- "0..1"`**.

5. **`MVC` pointing to concrete `*ServiceProxy` instead of `*Operations` interfaces** (`combined-uml.puml:875-878`)
   - **Current:** `MVC ..> DonationServiceProxy`, `PaymentServiceProxy`, `RefundServiceProxy`, `EventRegistrationServiceProxy`
   - **Problem:** Even with MVC abstracted, the core rule of the Protection Proxy pattern is that the client (`MVC`) depends on the **Subject interface**, not the concrete proxy class. In code, all controllers inject `DonationOperations`, `PaymentOperations`, `RefundOperations`, and `EventRegistrationOperations` (Spring resolves `@Primary`).
   - **Fix:** Point `MVC ..>` to the 4 `*Operations` interfaces instead.

6. **Java `record`s (`ResourceCommandHistoryResponse` & `Entry`) misrepresented as mutable classes** (`combined-uml.puml:623-634`)
   - **Code** (`dto/ResourceCommandHistoryResponse.java:6-9`):
     ```java
     public record ResourceCommandHistoryResponse(boolean canUndo, String undoDescription, List<Entry> entries) {

         public record Entry(long id, String action, String commandType, String description, String timestamp) { }
     }
     ```
   - **Why the current UML is wrong:**
     1. **Visibility & mutability:** In Java, a `record` automatically generates **`private final`** fields (immutable — cannot be modified directly) plus **`public`** accessor methods (e.g., `canUndo()`, `entries()`). Writing `+ canUndo: boolean` with `+` in UML means a **public, editable field** (`public boolean canUndo;`), which is the opposite of how a Java `record` works.
     2. **Stereotype:** Just like `CardPaymentProcessor <<final>>`, Java records should be marked with `<<record>>`.
     3. **Nesting:** `Entry` is declared *inside* `ResourceCommandHistoryResponse` (`ResourceCommandHistoryResponse.Entry`), not as a top-level class. In UML, the standard symbol for a nested/inner class is `+--` (a line with a circle-plus `⊕` on the outer class).

   - **Before (Current UML):**
     ```plantuml
     class ResourceCommandHistoryResponse {
       + canUndo: boolean
       + undoDescription: String
       + entries: List<Entry>
     }
     class Entry {
       + id: long
       + action: String
       + commandType: String
       + description: String
       + timestamp: String
     }
     ```

   - **After (Accurate UML):**
     ```plantuml
     class ResourceCommandHistoryResponse <<record>> {
       - canUndo: boolean {final}
       - undoDescription: String {final}
       - entries: List<Entry> {final}
       + canUndo(): boolean
       + undoDescription(): String
       + entries(): List<Entry>
     }
     class Entry <<record>> {
       - id: long {final}
       - action: String {final}
       - commandType: String {final}
       - description: String {final}
       - timestamp: String {final}
     }
     ResourceCommandHistoryResponse +-- Entry
     ```
     *(Accessor methods can be omitted to keep boxes compact — the key fixes are `- ... {final}`, `<<record>>`, and `ResourceCommandHistoryResponse +-- Entry`.)*

---

### C. Wrong Multiplicities

7. **`DonationStrategyContext o-- "1" DonationStrategy`** (`combined-uml.puml:262`)
   - **Problem:** `DonationStrategyContext` stores `Map<String, DonationStrategy> strategies` (`0..*`) AND a nullable active `strategy` (`0..1`). `"1"` is inaccurate.
   - **Fix:** Use **`"0..*"`** (or draw both `"0..*"` for `strategies` and `"0..1"` for active `strategy`).

8. **`MacroCommand o-- "1..*" Command`** (`combined-uml.puml:640`)
   - **Problem:** `MacroCommand(Command[] commands)` does not require a non-empty array.
   - **Fix:** Change `"1..*"` to **`"0..*"`**.

9. **`ResourceCommandInvoker o-- "0..2" Command`** (`combined-uml.puml:641`)
   - **Problem:** `ResourceCommandInvoker` has **3** `Command` fields (`noCommand`, `command`, `undoCommand`), all initialized to `new NoCommand()` so it is never empty.
   - **Fix:** Change `"0..2"` to **`"1..3"`** (and optionally add `ResourceCommandInvoker *-- "1" NoCommand`).

10. **Nullable `@ManyToOne` domain associations marked `"1"` instead of `"0..1"`**
    All 5 of these use default `@ManyToOne` (`optional = true`) / nullable foreign keys in JPA:
    - `Donation` — `DonationType` (`combined-uml.puml:140`) → **`"0..1"`** on `DonationType`
    - `ResourceCategory` — `Resource` (`combined-uml.puml:192`) → **`"0..1"`** on `ResourceCategory`
    - `Event` — `EventCategory` (`combined-uml.puml:223`) → **`"0..1"`** on `EventCategory`
    - `Ticket` — `EventRegistration` (`combined-uml.puml:225`) → **`"0..1"`** on `Ticket`
    - `Beneficiary` — `BeneficiaryCategory` (`combined-uml.puml:232`) → **`"0..1"`** on `BeneficiaryCategory`

---

### D. Self-Contradictions & Missing Links Between Classes Already in the UML

11. **`Donor "1" -- "0..*" Donation : makes`** (`combined-uml.puml:227`)
    - **Problem:** Directly contradicts `Donation`'s own attribute `- donor: User` on line 85 (and `Donation.java:54-56`, where `@ManyToOne private User donor;` is nullable).
    - **Fix:** Link `Donation` to **`User`** with multiplicity **`"0..1"`** (`User "0..1" -- "0..*" Donation` or `Donation "0..*" --> "0..1" User`).

12. **Missing `EventRegistration` – `Event` association**
    - **Problem:** `EventRegistration` lists `- event: Event` (`combined-uml.puml:219`, `EventRegistration.java:20-22` with `optional = false`), and `Event` is in the same package, yet no association line connects them.
    - **Fix:** Add `Event "1" -- "0..*" EventRegistration` (or `EventRegistration "0..*" --> "1" Event`).

13. **Missing 4 intra-package arrows in Protection Proxy** (`combined-uml.puml:821-839`)
    - The fields are already written inside the UML class boxes, but their arrows are missing:
      - `UserDonationHandler --> AccessPolicy`
      - `UserEventRegistrationHandler --> AccessPolicy`
      - `UserPaymentHandler --> DonationOperations`
      - `UserRefundHandler --> DonationOperations`

14. **Missing `EventRegistrationFacade --> EventRegistrationOperations`**
    - `EventRegistrationFacade` already lists `- registrationService: EventRegistrationOperations {final}` (`combined-uml.puml:545`), and `EventRegistrationOperations` is in the diagram, but no arrow connects them.

15. **Reversed `Donation ..> DocumentFactory` link** (`combined-uml.puml:855`)
    - **Problem:** `DocumentFactory.createDocument(donation: Donation)` takes `Donation` as input and `ReceiptDocument`/`TaxDocument` hold `- donation: Donation`. `Donation` never references `DocumentFactory`.
    - **Fix:** Reverse to **`DocumentFactory ..> Donation`** (and/or add `MVC ..> DocumentFactory`).

---

## 2. Acceptable Due to Intentional MVC Abstraction (Can Pass)

These do **not** need to be changed unless you want a stricter implementation-level diagram:

- **`Donation ..> DonationStrategyContext`** and **`DonationSubject ..> Donation`**: Conceptual domain-anchor links standing in for `DonationService` (consistent with the abstracted MVC design).
- **Omitting real `*Service` classes and `*Operations <|.. *Service` realizations**: Services are intentionally collapsed into `MVC <<Architecture>>`.
- **Omitting `MVC ..> AccessPolicy`**: Controllers are abstracted into `MVC`.
- **Omitting Spring config / extra DTO classes**: `PaymentGatewayConfiguration`, `AdminReportSummary`.
- **Omitting constructors, trivial getters/setters, private helpers, and overridden interface methods on `*ServiceProxy`**: Keeps class boxes compact and readable.
- **Omitting secondary cross-package dependencies**: `PaymentProcessor ..> Donation`/`Transaction`, `ResourceInventory ..> Beneficiary`, `DistributeResourceCommand --> ResourceDistribution`, `DocumentFactory ..> Document`, `PaymentGateway ..> GatewayResult`.
- **Undirected `--` on Domain Model associations**: Standard conceptual domain-model style (though `-->` is stricter for unidirectional JPA `@ManyToOne`).
- **`..>` for enum usage** (`Donation ..> DonationStatus`, `Transaction ..> TransactionType/Status`): Widely accepted in UML (though `--> "1"` is stricter for persisted non-null enum fields).

---

## 3. Optional / Minor Polish

- **Missing persisted fields on `Event`** (`Event.java:32-42`): `- decoratorFundraising: boolean`, `- decoratorReminder: boolean`, `- decoratorFollowUp: boolean`, `- decoratorFundraisingGoal: String`.
- **Missing relation fields on `Transaction`** (`Transaction.java:20-27`): `- donation: Donation`, `- originalTransaction: Transaction` (for consistency with other model classes that list their `@ManyToOne` fields).
- **Missing `{final}` modifiers**:
  - `Donation`: `pendingState`, `completedState`, `cancelledState`, `refundedState`
  - `PendingState`, `CompletedState`, `CancelledState`, `RefundedState`: `donation`
  - `AdminReportData`: all 5 fields
- **Missing `"1"` multiplicities** on 1-to-1 fields:
  - `EventDecorator o-- "1" EventComponent`
  - `CardPaymentProcessor --> "1" PaymentGateway`
  - `DistributeResourceCommand --> "1" ResourceInventory`
  - `RestockResourceCommand --> "1" ResourceInventory`
  - `DonationEmailNotifier --> "1" EmailGateway`
  - `DonationSmsNotifier --> "1" SmsGateway`
- **DTO getters & Handler methods**: Adding getters to `GatewayResult` / `AdminReportData` (to match `EventRegistrationSummary`/`Overview`) and listing methods on the 8 Protection Proxy `*Handler` classes so they don't appear empty of behavior.

---

## 4. Verified Accurate Highlights

- **Adapter Pattern (`EmailAdapter *-- "1" ExternalEmailProvider`, `SmsAdapter *-- "1" ExternalSmsProvider`)**: Composition `*--` is **100% accurate** — both external providers are instantiated directly inside the adapters with `new`, not injected.
- **Factory Method + Singleton** (`ReceiptDocumentFactory`, `TaxDocumentFactory`), **Observer Pattern** (`DonationObserver`, `EventObserver`, including package-private `~` visibility), **Decorator Pattern** (`Event ..|> EventComponent`, `EventDecorator`), **Template Method** (`PaymentProcessor`, `<<final>>` concrete processors), and **Real Report data ownership** (`Real*Report *-- "1" AdminReportData`) all match the Java implementation accurately.
