# ⏳ Bash Rok

Android app (APK) za odbrojavanje rokova i pametne bilješke – glassmorphism dizajn.

## Funkcije

**Rokovi**
- Upišeš početak (npr. danas) i trajanje (npr. 3 godine) **ili** tačan datum isteka
- Brojač uživo: godine · mjeseci · dani · sati · minute · sekunde + prsten napretka
- Opis, ikona i boja za svaki rok
- Na dan isteka **alarm** (zvoni u krug dok ga ne otvoriš), u vrijeme koje izabereš
- Opcionalno upozorenje 1 / 7 / 30 / 90 dana prije
- Dugme "Testiraj alarm" da čuješ kako zvoni
- Alarmi ostaju i nakon restarta telefona

**Bilješke**
- Tekst + lista za štikliranje s progresom
- Označi bilješku kao završenu (filter Aktivne / Završene)
- 🎙 Glasovne bilješke (snimanje s talasom, play/pauza)
- ✏️ Crtanje sa S Pen-om: pritisak olovke = debljina linije, dugme na S Pen-u = gumica,
  olovka / marker / gumica, boje, poništi/vrati, tamna / papir / kockice pozadina,
  "Samo S Pen" (prst ne crta – dlan ne pravi tragove)

## Kako dobiti APK

1. Napravi novi repo na GitHubu (npr. `bashrok`)
2. Uploaduj **sve** iz ovog foldera (uključujući `.github` folder)
3. GitHub Actions sam builda APK (~5 min) → **Releases** → `BashRok.apk`
4. Instaliraj na telefon (dozvoli "instalaciju iz nepoznatih izvora")

Ako `.github` folder ne pređe pri uploadu: na GitHubu klikni *Add file → Create new file*,
upiši ime `.github/workflows/build.yml` i zalijepi sadržaj tog fajla.

Svaki novi push pravi novu verziju koja se instalira **preko** stare (podaci ostaju).
