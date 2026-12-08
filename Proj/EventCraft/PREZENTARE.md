# EventCraft - ghid de prezentare

EventCraft ajuta la planificarea unui eveniment, de exemplu un festival, separand
activitatile de productie, logistica si divertisment. Aplicatia gestioneaza mai multe
evenimente independente si calculeaza bugetul, timpul estimat si progresul sarcinilor.

## Demonstratie

1. Deschide `Proj/EventCraft` in IntelliJ IDEA ca proiect Gradle cu JDK 17 si ruleaza
   `EventCraftApplication`. Din PowerShell, intra in acelasi director si ruleaza
   `.\gradlew.bat bootRun`.
2. Deschide `http://localhost:8080`. La prima pornire, selecteaza festivalul demonstrativ
   si extinde categoriile si activitatile. Arata notitele, cheltuielile, duratele si sarcinile.
3. Creeaza un eveniment separat cu **New event**. Adauga categoria `Logistics` si
   activitatea `Stage setup`. Adauga o notita, o cheltuiala de 100 RON, o durata de 30 minute
   si o sarcina.
4. Bifeaza si debifeaza sarcina. Progresul pentru acel eveniment trece de la 0% la 100% si
   inapoi. Editeaza cheltuiala la 150 RON si arata noul total si costul categoriei.
5. Sterge activitatea dupa confirmare. Copiii ei dispar, iar rezumatul se recalculeaza.
   Selecteaza din nou festivalul demonstrativ. Evenimentul creat separat are propriile date.
6. Pentru a arata persistenta, opreste si reporneste aplicatia. Verifica evenimentul nou.

## Cum functioneaza

- **Arbore si Composite**. `Element` este componenta comuna. `Event`, `Category` si
  `Activity` extind `CompositeElement` si au metode de adaugare, eliminare si acces la
  copii. Frunzele `Note`, `Expense`, `Duration` si `Task` resping copiii. Fiecare
  ramura accepta tipurile de la urmatorul nivel, iar fiecare copil are un singur parinte.
- **Visitor**. Pentru rezumat, serviciul creeaza un `SummaryVisitor` si apeleaza
  `event.accept(visitor)`. Fiecare nod selecteaza metoda `visit` pentru tipul lui.
  Vizitatorul parcurge copiii din ramuri, aduna cheltuielile ca `BigDecimal`, aduna
  minutele si numara activitatile si sarcinile. Pentru o categorie salveaza diferenta
  dintre costul total de dupa vizitare si costul de dinaintea ei.
- **Command**. Controllerul construieste un `AddCommand`, `UpdateCommand`,
  `DeleteCommand` sau `UpdateTaskStatusCommand`. Toate implementeaza `Command`.
  `CommandExecutor` cheama `execute()`, iar comanda apeleaza operatia din `EventService`.
- **Adapter**. Serviciul foloseste interfata `EventStore`. Implementarea
  `EventRepositoryAdapter` apeleaza `ElementRepository`, repository-ul Spring Data JPA.
- **Dependency Injection**. Spring creeaza componentele si transmite dependintele
  prin constructori. De exemplu, `EventService` primeste un `EventStore`.
- **REST si frontend**. Interfata HTML, CSS si JavaScript apeleaza rutele REST prin
  Fetch API si trimite JSON. Dupa modificari, cere din nou arborele si rezumatul.
  Afisarea foloseste noduri DOM si `textContent`.
- **H2**. Hibernate mapeaza toate tipurile intr-o tabela cu un discriminator pentru tip
  si o cheie externa catre parinte. Aplicatia pastreaza baza pe disc, intr-un fisier
  propriu. Datele demo sunt create o singura data, cu ajutorul unui marcaj persistent.
- **Git**. `proj-eventcraft` porneste din `master`. Ramurile `proj-setup`,
  `proj-composite`, `proj-persistence`, `proj-rest-api`, `proj-summary`,
  `proj-web-interface` si `proj-testing` contin commit-urile etapelor, integrate cu merge.

## Intrebari posibile

**Cum este blocata adaugarea unei categorii sub o activitate?**

`CompositeElement.add` verifica tipul copilului prin regula ramurii. `Activity` accepta
doar frunze. Aplicatia cauta si parintele in arborele evenimentului cerut.

**De ce folosesti Visitor pentru statistici?**

Fiecare tip trimite vizitatorul la supraincarcarea potrivita. Formulele si acumulatoarele
raman in `SummaryVisitor`, separat de regulile de construire a arborelui.

**Cum calculezi progresul daca nu exista sarcini?**

Rezultatul este 0%. Altfel, calculez `100 * finalizate / total`, rotunjit la doua zecimale.

**Cum eviti pierderea preciziei la cheltuieli?**

In backend folosesc `BigDecimal`. In H2, fiecare suma are doua zecimale. Totalul
aduna sumele fara aproximarea numerelor in virgula mobila.

**De ce nu serializezi entitatile JPA direct?**

`ElementView` contine campurile de afisat si lista copiilor. Serviciul construieste
DTO-ul in tranzactie. JSON-ul rezultat urmeaza arborele intr-un singur sens.

**Ce se intampla cand stergi o categorie?**

Hibernate elimina categoria si ramura ei prin cascada si `orphanRemoval`. Rezumatul
este recalculat din nodurile ramase la urmatorul GET.
