# EventCraft — Event Planning Manager

EventCraft organizează mai multe evenimente independente. Fiecare are propriul arbore
`Event → Category → Activity → (Note | Expense | Duration | Task)`. Din interfața web poți
crea, consulta, edita și șterge toate tipurile de noduri, poți extinde sau restrânge categoriile
și activitățile și poți finaliza sau redeschide sarcinile.

Dashboard-ul afișează costul total și costul pe categorii în RON, suma duratelor în minute,
numărul categoriilor și al activităților, numărul sarcinilor finalizate și restante și procentul
de finalizare. Când nu există sarcini, progresul este 0%. Interfața reîncarcă arborele și
statisticile după fiecare operație care schimbă datele.

## Pornire

Ai nevoie de un **JDK 17**. La prima rulare Gradle Wrapper descarcă Gradle, iar Gradle
descarcă dependențele. EventCraft rulează independent de Book.

În IntelliJ IDEA, deschide directorul `Proj/EventCraft` ca proiect Gradle și selectează JDK 17
pentru project SDK și Gradle JVM. Rulează clasa `com.example.eventcraft.EventCraftApplication`
cu directorul de lucru setat la rădăcina EventCraft. Poți rula și taskul Gradle `bootRun`.

Rulează aceste comenzi din rădăcina repository-ului în PowerShell.

```powershell
cd Proj/EventCraft
.\gradlew.bat bootRun
```

Pe Linux, rulează comanda din directorul EventCraft.

```bash
./gradlew bootRun
```

Deschide [http://localhost:8080](http://localhost:8080). Pentru alt port, setează variabila
`SERVER_PORT` înainte de a porni aplicația sau transmite argumentul Gradle
`--args="--server.port=8090"`.

## Baza de date

JPA și Hibernate persistă arborele în H2 la `./data/eventcraft.mv.db`, raportat la directorul
de lucru. Entitățile folosesc o singură tabelă cu un discriminator pentru tip și o cheie
externă către părinte. Ștergerea unui părinte elimină și descendenții. Spring păstrează
schema și datele între porniri cu `spring.jpa.hibernate.ddl-auto=update`.

La prima pornire, `DemoInitializer` creează un festival cu două categorii, trei activități
și exemple pentru fiecare tip de frunză. Un marcaj salvat în aceeași tranzacție ca festivalul
permite ștergerea lui definitivă. Setează `EVENTCRAFT_DEMO_ENABLED=false` înainte de prima
pornire dacă vrei să începi cu o bază goală.

## API REST

Trimite corpul cererilor în JSON.

| Metodă | Rută | Operație |
| --- | --- | --- |
| GET | `/api/events` | Listează evenimentele. |
| POST | `/api/events` | Creează un eveniment. |
| GET | `/api/events/{eventId}` | Returnează evenimentul și arborele. |
| PUT | `/api/events/{eventId}` | Modifică numele și descrierea evenimentului. |
| DELETE | `/api/events/{eventId}` | Șterge evenimentul și arborele. |
| POST | `/api/events/{eventId}/elements` | Adaugă un nod sub părintele dat. |
| GET | `/api/events/{eventId}/elements/{elementId}` | Returnează un nod și descendenții lui. |
| PUT | `/api/events/{eventId}/elements/{elementId}` | Modifică datele nodului. |
| DELETE | `/api/events/{eventId}/elements/{elementId}` | Șterge nodul și descendenții. |
| PATCH | `/api/events/{eventId}/tasks/{taskId}` | Actualizează câmpul boolean `completed`. |
| GET | `/api/events/{eventId}/summary` | Returnează costuri, durate, numărători și progres. |

Trimite următorul obiect la `POST /api/events` pentru a crea un eveniment.

```json
{"name":"Film festival","description":"An evening of outdoor screenings"}
```

Dacă evenimentul primește ID-ul 42, poți adăuga categoria cu `POST /api/events/42/elements`.

```json
{"parentId":42,"type":"CATEGORY","data":{"name":"Logistics","description":"Venue setup"}}
```

Pentru un element terminal folosește ID-ul activității. Câmpurile specifice sunt `text`
pentru `NOTE`, `amount` pentru `EXPENSE` (RON, maximum două zecimale), `minutes` pentru
`DURATION` (întreg nenegativ) și `completed` pentru `TASK` (implicit `false` la creare).
`name` este obligatoriu pentru toate tipurile, iar `description` este opțional pentru
`EVENT`, `CATEGORY` și `ACTIVITY`. La `PUT`, trimite doar datele editabile din `data`. Părintele și tipul sunt fixe.
Dacă la editarea unei sarcini omiți `completed`, starea ei se
păstrează.

Crearea răspunde cu `201 Created` și antetul `Location`, iar ștergerea cu `204 No Content`.
Cererile invalide primesc `400 Bad Request`. Un ID inexistent sau un nod care aparține altui
eveniment primește `404 Not Found`. Erorile de validare și de căutare includ câmpul `message`.

## Structură și șabloane de proiectare

| Pachet | Responsabilitate |
| --- | --- |
| `model` | Entitățile și regulile arborelui |
| `controller`, `dto`, `exception` | Contractul HTTP și erorile |
| `service`, `command`, `visitor` | Operațiile, tranzacțiile și statisticile |
| `persistence`, `repository` | Adapter-ul, Spring Data JPA și inițializarea datelor demo |
| `src/main/resources/static` | Interfața HTML, CSS și JavaScript cu Fetch API |

- **Composite** folosește componenta `Element` și ramurile `Event`, `Category` și `Activity`,
  care extind `CompositeElement`. `Note`, `Expense`, `Duration` și `Task` sunt frunze.
  Fiecare ramură controlează tipurile de copii permise. Un copil are cel mult un părinte,
  iar ierarhia strictă exclude ciclurile.
- **Visitor** folosește `Visitor`, `SummaryVisitor` și metoda `accept` din fiecare nod.
  `SummaryVisitor` vizitează copiii ramurilor și adună valorile întâlnite. `EventService`
  creează un vizitator nou la fiecare cerere de rezumat.
- **Command** folosește `Command<T>`, `AddCommand`, `UpdateCommand`, `DeleteCommand`
  și `UpdateTaskStatusCommand`. `EventController` trimite comenzile la `CommandExecutor`,
  iar fiecare comandă apelează operația corespunzătoare din `EventService`.
- **Adapter** folosește `EventStore` ca interfață a aplicației.
  `EventRepositoryAdapter` adaptează operațiile din `ElementRepository` (Spring Data JPA)
  la această interfață.
- **Dependency Injection** folosește constructori pentru a conecta controllerul, executorul,
  serviciul și adapter-ul la componentele Spring necesare.

Diagrama claselor se află în [eventcraft-diagram.puml](eventcraft-diagram.puml), iar ghidul de
demonstrație în [PREZENTARE.md](PREZENTARE.md).

## Verificare

```powershell
.\gradlew.bat clean build
.\gradlew.bat test
```

Pe Linux folosește `./gradlew clean build` și `./gradlew test`. Raportul HTML al testelor este în
`build/reports/tests/test/index.html`. Testele unitare verifică regulile Composite și calculele
Visitor. Testele de integrare verifică API-ul, cascada în H2 și servirea interfeței, iar testul
cu H2 pe disc repornește contextul Spring și verifică datele persistate.

## Istoric Git

`proj-eventcraft` pornește din `master`. Fiecare etapă s-a dezvoltat și verificat pe propria
ramură, apoi a fost integrată printr-un commit de merge. Ramurile sunt
`proj-setup`, `proj-composite`, `proj-persistence`, `proj-rest-api`, `proj-summary`,
`proj-web-interface` și `proj-testing`.
