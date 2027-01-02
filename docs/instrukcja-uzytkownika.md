# Projektant — instrukcja użytkownika

Projektant to graficzny edytor raportów (Java/Swing) do tworzenia wizualnych,
drukowalnych raportów opartych na danych z bazy. Raport zapisuje się jako plik
`.zrpt`, a dane pobierane są zapytaniami SQL wykonywanymi przez JDBC.

> English version: [User manual](user-manual.md)

---

## 1. Wymagania i uruchomienie

- Środowisko wykonawcze Java zgodne z zbudowaną wersją aplikacji (projekt jest
  kompilowany dla Java 25) — potrzebne do uruchomienia `Projektant.jar` lub klas z `bin/`.
- Biblioteki z katalogu `library/` (`okapibarcode-0.5.2.jar`, `openpdf-1.3.45.jar`) —
  kody kreskowe/QR oraz eksport PDF.
- Sterownik JDBC bazy danych w katalogu `drivers/`. Umieść plik JAR bazy w tym katalogu.

Uruchamianie **z katalogu roboczego aplikacji** (katalog z `projektant.config`),
np. z wyeksportowanego JAR-a:

```text
java -jar Projektant.jar
```

Uruchamianie z linii poleceń z compiled classes (PowerShell, katalog główny repo):

```powershell
java -cp "bin;resources;library/okapibarcode-0.5.2.jar;library/openpdf-1.3.45.jar" projektant.PMainWindow
```

Aplikację należy uruchamiać z katalogu zawierającego `projektant.config`, ponieważ
plik ustawień odczytywany i zapisywany jest względem bieżącego katalogu roboczego.

## 2. Konfiguracja

Ustawienia zapisywane są w pliku `projektant.config` w katalogu roboczym aplikacji:

```properties
JDBC.URL=jdbc:sqlite:test.db
LANG=EN
UNIT=px
USERNAME=
PASSWORD=
```

| Klucz | Znaczenie |
|---|---|
| `JDBC.URL` | Adres połączenia JDBC, np. `jdbc:sqlite:test.db`, `jdbc:postgresql://localhost:5432/baza` |
| `USERNAME`, `PASSWORD` | Dane logowania do bazy (puste dla SQLite; hasło zapisywane jest w postaci zaszyfrowanej) |
| `LANG` | Język interfejsu: `EN`, `PL`, `DE`, `FR` (zmiana także z menu **Język**) |
| `UNIT` | Jednostka miar edytora: `px`, `mm`, `cm` |
| `SNAP` | Czy włączone jest przyciąganie do siatki/przyciąganie komponentów |
| `MOVE_STEP` | Krok przesuwania (`Ctrl+strzałki`) i zmiany rozmiaru (`Shift+strzałki`) w bieżącej jednostce |
| `DEFAULT_FONT_BOLD`, `DEFAULT_FONT_SIZE` | Domyślna czcionka nowych komponentów (ustawiana w górnym pasku narzędzi) |

Adres JDBC, użytkownika i hasło zmienisz w menu **Ustawienia → Ustawienia połączenia**.
> Traktuj plik `projektant.config` jak plik z danymi dostępowymi — nie udostępniaj go
> osobom nieupoważnionym.

## 3. Pierwszy raport — krok po kroku

1. Uruchom aplikację. Nowy, pusty raport zawiera wstęgi: nagłówek raportu,
   nagłówek strony, wstęgę zwykłą, stopkę strony i stopkę raportu.
2. (Opcjonalnie) **Ustawienia → Ustawienia raportu**: rozmiar strony
   (m.in. A4, Letter, wizytówki, format niestandardowy w mm), orientacja
   pozioma/pionowa i marginesy.
3. (Opcjonalnie) **Ustawienia → Ustawienia połączenia**: adres JDBC, użytkownik,
   hasło. Dla PostgreSQL itp. upewnij się, że sterownik JDBC leży w `drivers/`.
4. Kliknij wstęgę zwykłą, aby z nią pracować. Otwórz jej SQL: kliknij wstęgę
   prawym przyciskiem myszy → **SQL** (lub dwuklik na wstędze). Wpisz zapytanie,
   np. `SELECT * FROM Table1`, i kliknij **Zapisz**.
5. Dodaj komponenty z lewego paska narzędzi (etykieta, kształt, linia, kod,
   grafika, wykres) — kliknij narzędzie, a potem miejsce na stronie.
6. Umieść komponenty w odpowiedniej wstędze i ustaw ich właściwości w panelu
   po prawej stronie (położenie, rozmiar, czcionka, kolor, tekst itd.).
   Dwuklik na komponencie tekstowym otwiera edytor tekstu.
7. Powiąż dane: w tekście etykiety wpisz `:KOLUMNA` (nazwa kolumny z zapytania
   wstęgi), np. `:NAZWA`. W kodzie kreskowym tekst działa tak samo.
8. **Widok → Podgląd** (`F5`) — aplikacja wykona zapytania i pokaże raport
   z prawdziwymi danymi.
9. **Plik → Zapisz** (`Ctrl+S`) — raport zapisze się jako `.zrpt`.
   **Plik → Eksportuj do PDF** (`Ctrl+E`) — eksport do pliku PDF.

## 4. Interfejs edytora

- **Lewy pasek narzędzi** — wybór trybu i komponentów: Przenieś, Zmień rozmiar,
  Etykieta, Kształt, Linia, Kod kreskowy, Grafika, Wykres.
- **Środek** — strona raportu z wstęgami i siatką. Przewijanie kółkiem myszy;
  powiększenie: menu **Widok** lub `Ctrl+PageUp`/`Ctrl+PageDown`.
- **Prawy panel** — właściwości zaznaczonych komponentów lub aktywnej wstęgi
  (po zaznaczeniu elementu panel odświeża się automatycznie).
- **Górny pasek** — krok przesuwania, domyślna czcionka nowych komponentów,
  przyciąganie (SNAP).

### Praca z komponentami

- Zaznaczanie: kliknięcie komponentu; przeciągnięcie na pustym obszarze zaznacza
  wiele komponentów (zaznaczenie prostokątem).
- Przesuwanie: przeciąganie w trybie Przenieś, precyzyjnie — `Ctrl+strzałki`
  (krok z ustawień). Zmiana rozmiaru: tryb Zmień rozmiar lub `Shift+strzałki`.
- Usuwanie: `Delete` lub menu kontekstowe (prawy przycisk myszy).
- Kopiowanie/wklejanie: `Ctrl+C` / `Ctrl+V` (także z menu kontekstowego).
- Wyrównywanie i rozkładanie: menu **Edycja → Wyrównaj komponenty** albo menu
  kontekstowe zaznaczenia — do lewej/prawej/góry/dołu, wyśrodkowanie w poziomie
  i pionie, równy rozkład w poziomie/pionie. Przyciąganie (SNAP) ułatwia równe
  ustawianie.
- Cofanie/ponawianie: **Edycja → Cofnij/Ponów** (`Ctrl+Z` / `Ctrl+Y`), także dla
  przesuwania, zmiany rozmiaru, usuwania i edycji SQL/kodu.
- Dwuklik na etykiecie/kodzie otwiera edytor tekstu; dwuklik na wstędze otwiera
  edytor jej SQL. Podpowiedź kolumn z bazy: `Ctrl+Spacja` w edytorze tekstu/kodu.
- **Widok → Lista komponentów** — przegląd i wybór komponentów raportu.
- Pełny ekran: **Widok → Przełącz pełny ekran** (`F11`, także `F12`).

### Właściwości wspólne

Po zaznaczeniu komponentu w prawym panelu ustawisz m.in.: nazwę, położenie
i rozmiar, kolejność w osi Z (który element jest „na wierzchu”), kolor tła
i tekstu, czcionkę (nazwa, rozmiar, pogrubienie, kursywa), wyrównanie tekstu
w poziomie i pionie, obramowanie, kąt obrotu oraz widoczność (`hidden`/`visible`).

## 5. Wstęgi

Wstęga to poziomy pas raportu. Komponent umieszczony we wstędze jest z nią
powiązany; dane wstęgi (wynik jej SQL) są dostępne dla jej komponentów.

| Typ wstęgi | Znaczenie |
|---|---|
| `NORMAL` (zwykła) | Powtarza się dla każdego wiersza wyniku swojego zapytania SQL |
| `CHILD` (pochodna) | Jak zwykła, ale używa danych wstęgi rodzica (relacja rodzic–dziecko); rodzic wybierany jest we właściwościach wstęgi |
| `HEADER` | Nagłówek raportu — raz na początku raportu |
| `FOOTER` | Stopka raportu — raz na końcu; tu działają agregaty po całym raporcie |
| `PAGEH` | Nagłówek strony — na każdej stronie |
| `PAGEF` | Stopka strony — na każdej stronie |
| `GROUPH` / `GROUPF` | Nagłówek/stopka grupowania — dla grup wyznaczonych kolumną „Grupuj po” wstęgi zwykłej |

Dodawanie i usuwanie: menu kontekstowe wstęgi (prawy przycisk myszy) —
**Dodaj wstęgę**, **Dodaj wstęgę przed/po**, **Usuń wstęgę**; wysokość wstęgi
zmienisz, przeciągając jej dolną krawędź.

We właściwościach aktywnej wstęgi (prawy panel po kliknięciu wstęgi) ustawisz
m.in.: nazwę, wysokość, typ wstęgi, czy wstęga jest ukryta, wstęgę rodzica
(dla pochodnej/grupującej) oraz kolumnę grupowania. Przyciski **SQL** i **Kod**
otwierają edytory zapytania i kodu wstęgi.

### SQL wstęgi i parametry

- Zapytanie SQL wstęgi edytujesz w **Edytor SQL** (menu kontekstowe wstęgi
  lub dwuklik na wstędze). Wynik zapytania dostarcza kolumn dla komponentów
  wstęgi.
- Parametry zapytania zapisujesz jako `:PARAM` w SQL, np.
  `SELECT * FROM Table2 WHERE ID = :ID`. Wartości parametrów ustawiasz w menu
  **Ustawienia → Parametry** (tabela nazwa–wartość) — są one podstawiane przy
  wykonywaniu zapytania. Parametry można też przekazać z linii poleceń
  (`nazwa=wartość`, patrz rozdz. 9).
- Dla wstęgi pochodnej parametry mogą pochodzić z wiersza wstęgi rodzica
  (kolumny rodzica są widoczne w zapytaniu dziecka).
- Testowanie zapytania: po otwarciu edytora SQL możesz uruchomić test select
  (okna z opisem pól wynikowych i wynikiem zapytania).

## 6. Komponenty

| Komponent | Opis |
|---|---|
| **Etykieta** | Tekst (zwykły, HTML lub RTF), formatowanie czcionki, interlinia, auto-rozszerzanie wysokości, obrót. Tekst może zawierać podstawienia `:KOLUMNA` (rozdz. 7). |
| **Kształt** | Prostokąt, koło, zaokrąglony prostokąt; kolor wypełnienia i obramowania. |
| **Linia** | Pozioma lub pionowa linia o ustawianej grubości. |
| **Kod kreskowy** | Typ kodu: QR, Code 128, EAN-8, EAN-13, UPC, Data Matrix, Aztec, PDF417. Treść kodu to tekst komponentu (może być `:KOLUMNA`). |
| **Grafika** | Obraz z pliku; plik obrazu jest osadzany w zapisywanym raporcie. |
| **Wykres** | Wykres słupkowy, liniowy lub kołowy zasilany własnym zapytaniem SQL: tytuł, kolumna kategorii, kolumna wartości, format liczby, kolor serii, legenda, wartości, siatka. W projekcie wykres pokazuje dane przykładowe/komunikat o braku danych. |

## 7. Tekst i podstawienia danych

W tekście komponentu (etykieta, kod kreskowy) możesz używać:

- `:KOLUMNA` — wartość kolumny z wyniku SQL wstęgi; bez formatu podstawiana
  jest surowa wartość. Kolumna/parametr o tej samej nazwie wygrywa nad
  placeholderami wbudowanymi (np. nie nadpisuj `:DATE`, jeśli masz kolumnę `DATE`).
- Formatowanie wartości inline:
  - `:KOLUMNA{dd.MM.yyyy}` — data wg wzorca `DateTimeFormatter`
  - `:KOLUMNA{#,##0.00}` — liczba wg wzorca `DecimalFormat`
  - `:KOLUMNA{date:yyyy-MM-dd}` / `:KOLUMNA{number:#,##0.00}` — wymuszony typ formatowania
- Domyślne formaty etykiety (panel właściwości): **Format daty** i **Format liczby**
  stosowane, gdy kolumna nie ma formatu inline.
- Wartości wbudowane: `:DATE{...}`, `:TIME{...}`, `:NOW`, `:PAGE`, `:PAGES`
  (bieżąca data/czas, numer strony, łączna liczba stron). Bez wzorca używany jest
  format daty/liczby komponentu (domyślnie `:DATE` = `dd.MM.yyyy`, `:TIME` = `HH:mm:ss`).
  Długie formy `:CURRENT_DATE`, `:CURRENT_TIME`, `:CURRENT_DATETIME`,
  `:PAGE_NUMBER`, `:TOTAL_PAGES` zawsze oznaczają wartości wbudowane.
- Liczby porządkowe: `:ROWNUM` (aliasy `:NR`, `:LP`) — numer wiersza z bieżącego
  zapytania (reset dla każdej wstęgi); `:GROUPROW` — numer wiersza w bieżącej
  grupie (na stopce grupy: liczba wierszy grupy).
- Agregaty (tylko stopka grupy `GROUPF` i stopka raportu `FOOTER`):
  `:SUM(KOLUMNA)`, `:AVG(...)`, `:MAX(...)`, `:MIN(...)`, `:COUNT(KOLUMNA)`,
  `:COUNT(*)` — zakresem są wiersze zamykanej grupy albo wszystkie wiersze
  raportu. Działa formatowanie, np. `:SUM(KOLUMNA){#,##0.00}`.
- Pomoc: okno pomocy formatowania otwiera `F1` w głównym oknie i w edytorach
  tekstu (poza edytorem kodu wstęgi, gdzie `F1` otwiera pomoc kodu).
- Błędny wzorzec formatu lub niepasujący typ wartości pozostawia wartość surową.

## 8. Kod wstęgi

Kod wstęgi (menu kontekstowe wstęgi → **Edytuj kod**, przycisk **Test** w edytorze
weryfikuje składnię bez wykonywania) wykonuje się dla każdego wiersza danych
i może warunkowo zmieniać właściwości komponentów lub samej wstęgi.

Składnia:

```text
Label1.visible = false;
Label1.text = "Razem";
Label1.bg = #FFCC00;
if (fields.KWOTA > 100 && comp.width >= 200) { Label1.bg = #FF0000; }
else if (IsEmpty(:NAME)) { Label1.text = Iif(IsEmpty(:NAME), "-", Upper(:NAME)); }
else { Wynik1.hidden = true; }
```

- Przypisania: `NazwaKomponentu.wlasciwosc = wartosc;` (dowolna właściwość
  komponentu, m.in. `text`, `visible`, `width`, `height`, `x`, `y`, `rotation`)
  oraz `nazwa.setWlasciwosc(wartosc);`. Wstęga: `nazwa.hidden = true;`.
- Skróty właściwości: `bg`, `fg`, `bold`, `italic`, `fontName`, `fontSize`,
  `halign`, `valign`, `x`, `y`, `rotation`, `dateFormat`, `numberFormat`.
- Dane: `fields.NAZWA` (bieżący wiersz), `params.NAZWA` (parametry),
  `DataService.FieldList.NAZWA`, `DataService.Parameters.NAZWA` lub `:NAZWA`
  (najpierw `FieldList`, potem parametry; nazwy bez względu na wielkość liter).
  Przypisanie do pola/parametru tworzy wpis, jeśli go brak:
  `params.ROK = 2026;`. `fields.ROWNUM`/`fields.GROUPROW` działają jak w tekście.
- Warunki: `if (...) { ... } else if (...) { ... } else { ... }`; operatory
  `== != < <= > >= && || !` oraz arytmetyka `+ - * /`.
- Zmienne lokalne jednego wykonania: `suma = 0; suma += fields.KWOTA;`,
  `var x = ...;`, odczyt przez `vars.nazwa`. Nazwy zmiennych niezależne od
  wielkości liter.
- Kolory: `#RRGGBB`, `#RRGGBBAA`, `R,G,B[,A]` albo nazwa koloru.
- Wartości logiczne `true`/`false`; funkcje pomocnicze (m.in. `Iif`, `Coalesce`,
  `Nvl`, `IsEmpty`, `IsBlank`, `IsNumber`, `Len/Trim/Upper/Lower`, `Substring`,
  `Replace`, `StartsWith/EndsWith/IndexOf`, `Contains/ContainsIgnoreCase`,
  `Round`, `Floor/Ceil/Abs`, `Min/Max`, `ToNumber/ToInt`, `ToString`,
  `FormatNumber`, `FormatDate`, `Now()`, `Today()`).
- Podpowiedź kolumn bazy w edytorze kodu: `Ctrl+Spacja`.
- Pomoc dotyczącą kodu otwiera `F1` w edytorze kodu wstęgi.

Uwaga: rozmiary we właściwościach i kodzie podawane są w pikselach wewnętrznych
(1 mm = 5 px), niezależnie od wybranej jednostki wyświetlania.

## 9. Podgląd, PDF i drukowanie

- **Podgląd** (**Widok → Podgląd** lub `F5`): generuje raport z bieżących danych
  (zapytania wstęg, kody wstęg) i pokazuje go w oknie podglądu. Podgląd służy
  do sprawdzenia wyglądu wynikowego — nie jest edytorem; zamyka go przycisk
  **Zamknij**.
- **Eksport do PDF** (**Plik → Eksportuj do PDF**, `Ctrl+E`): wykonuje raport
  i zapisuje wynik do wskazanego pliku PDF (bez drukarki).
- **Linia poleceń (bez GUI)** — zapisany raport `.zrpt` można wydrukować albo
  wyeksportować do PDF bez otwierania edytora:

```text
java -jar Projektant.jar --print <raport.zrpt> <nazwa drukarki> [param=wartosc ...]
java -jar Projektant.jar --pdf <raport.zrpt> <plik.pdf> [param=wartosc ...]
```

  Formę `--print` można pominąć (`java -jar Projektant.jar <raport.zrpt> <drukarka>`).
  Dodatkowe argumenty `nazwa=wartosc` są przekazywane do raportu jako parametry
  (odpowiadają placeholderom `:PARAM` w SQL). Z compiled classes zamiast JAR-a:
  `java -cp "bin;resources;library/okapibarcode-0.5.2.jar;library/openpdf-1.3.45.jar" projektant.PMainWindow --pdf <raport.zrpt> <plik.pdf>`.
  Sam jeden argument `<raport.zrpt>` otwiera raport w GUI.

## 10. Pliki i format raportu

- Raporty zapisywane są jako pliki `.zrpt` (archiwum ZIP) zawierające
  `components.xml` (ustawienia strony/raportu i definicje komponentów) oraz
  `bands.xml` (definicje wstęg: nazwa, wysokość, typ i ich zapytania SQL).
- Menu **Plik**: Nowy (`Ctrl+N`), Otwórz (`Ctrl+O`), Zapisz (`Ctrl+S`),
  Zapisz jako (`Ctrl+Shift+S`), Eksportuj do PDF (`Ctrl+E`), Zamknij (`Alt+F4`).
  Przy zapisie pliku, który już istnieje, program pyta o potwierdzenie zastąpienia.
- Obrazy umieszczone w raporcie są osadzane w pliku raportu (kodowane),
  komponent wykresu przechowuje własne zapytanie SQL.

## 11. Skróty klawiaturowe

| Skrót | Działanie |
|---|---|
| `Ctrl+N` / `Ctrl+O` / `Ctrl+S` / `Ctrl+Shift+S` | Nowy / Otwórz / Zapisz / Zapisz jako |
| `Ctrl+E` | Eksportuj do PDF |
| `Ctrl+Z` / `Ctrl+Y` | Cofnij / Ponów |
| `Ctrl+C` / `Ctrl+V` | Kopiuj / Wklej zaznaczone komponenty |
| `Delete` | Usuń zaznaczone komponenty |
| `F5` | Podgląd |
| `F11` (też `F12`) | Pełny ekran |
| `Ctrl++` / `Ctrl+-` | Przybliż / Oddal |
| `Ctrl+PageUp` / `Ctrl+PageDown` | Przybliż / Oddal (krok 0,25) |
| `Ctrl+strzałki` | Przesuń zaznaczone o krok (`MOVE_STEP`) |
| `Shift+strzałki` | Zmień szerokość/wysokość zaznaczonych o krok |
| `F1` | Pomoc formatowania (w edytorze kodu wstęgi: pomoc kodu) |
| `Ctrl+Spacja` | Podpowiedź kolumn z bazy (w edytorach tekstu i kodu) |

## 12. Rozwiązywanie problemów

- **Podgląd pusty / brak danych**: sprawdź SQL wstęgi (czy zwraca wiersze),
  ustawienia połączenia i sterownik JDBC w `drivers/` oraz wartości parametrów
  (`Ustawienia → Parametry`). Przetestuj zapytanie testem select w edytorze SQL.
- **Placeholder `:KOLUMNA` nie podstawia się**: upewnij się, że nazwa kolumny
  istnieje w wyniku SQL wstęgi (wielkość liter bez znaczenia), a komponent jest
  w tej wstędze. Na stopce strony/nagłówku i w wstędze zwykłej agregaty
  (`:SUM(...)` itd.) świadomie pozostają niepodmienione — działają tylko na
  stopce grupy i stopce raportu.
- **Kolumna o nazwie placeholdera wbudowanego** (np. kolumna `DATE`)
  wygrywa dla form krótkich (`:DATE`) — użyj długiej formy albo zmień nazwę kolumny.
- **Błędne formatowanie dat/liczb**: sprawdź wzorzec (data: `DateTimeFormatter`,
  liczba: `DecimalFormat`) i typ wartości; program pozostawia wówczas wartość surową.
  Pomoc: `F1` w edytorze tekstu.
- **Kod wstęgi nie działa**: użyj przycisku **Test** w edytorze kodu (waliduje
  składnię i nazwy właściwości bez wykonywania) oraz pomocy `F1`.
- **Sterownik bazy nie jest znajdowany**: umieść plik JAR sterownika JDBC
  w katalogu `drivers/` i sprawdź `JDBC.URL` w `projektant.config` (aplikację
  uruchamiaj z katalogu zawierającego ten plik).
- **Eksport PDF/druki z CLI nie działa**: sprawdź ścieżki plików raportu/PDF,
  nazwę drukarki oraz to, czy uruchomiony JAR został wyeksportowany z bieżących
  źródeł (zawiera biblioteki z `library/`).
- **Zły separator dziesiętny / format liczby**: separator dziesiętny raportu
  ustawisz w oknie **Ustawienia raportu**, a format liczb pojedynczych
  komponentów — wzorcem formatu liczby (patrz rozdz. 7).
