# Datenschutz · Oh My Marx — DRAFT (chat_public ❓8 · not live, not legal advice)
_🤖 draft @1211 #596 fr README § Online bits + Known gaps · 🦠 reads ½ min · ❓ Impressum pick (a · b · c) fills § Verantwortlich · 1 generator / lawyer ck b4 th public push_
_wiring aftr 🦠 ok: web `/datenschutz` (page tpl) + app ⓘ links (Stammtisch rules box · Lesesaal ⓘ · Kreis ⓘ) ➡ same txt EN + DE_

---

## Verantwortlich
❓ = Impressum pick: a 🦠's name + address · b c/o address service (rec) · c none

## Was auf deinem Handy bleibt
Lesezeichen, Notizen, Stempel, Leseplan und Einstellungen. Die App schickt sie nirgendwohin.

## Was mit scagent.de spricht (Server in Deutschland)
1. **Update-Check** · liest `version.json` · keine Daten von dir.
2. **Mitlesen-Zähler** · anonym: Seitenschlüssel + ein zufälliger Tages-Token, keine IP, kein Konto.
3. **Stimmen + Hörbuch** · Download von Audio-Dateien, nur wenn du sie lädst · der Webserver protokolliert diese Abrufe nicht.
   - App-Download (APK) + Seitenaufrufe: gezählt ohne IP-Adresse, 14 Tage
   - _src: ops Caddyfile read by M8 @1211 #596, not live-ckd ➡ ops live ck at its nxt order_
4. **Kommentare, Lesekreise, Stammtisch** (Matrix-Server) · erst wenn du etwas schreibst oder einem Kreis beitrittst:
   - die App legt ein Konto an: zufälliger Name `@name-ab12:scagent.de` + Passwort, beides nur auf deinem Handy
   - gespeichert: dein Anzeigename, deine Nachrichten, deine Amen, wem du folgst / wen du ausblendest (Ignorier-Liste)
   - **1 IP-Adresse pro Gerät**: die zuletzt gesehene, bei jeder Nutzung überschrieben, keine Historie, kein Zeitlimit (weg, wenn das Gerät auf dem Server gelöscht wird)
   - der Webserver davor loggt eine IP nur bei der Konto-Anlage, höchstens 48 Stunden (Schutz vor Massen-Anmeldungen) ⚠️ M8 @1211 (corrected): Caddyfile matrix_reg = roll 24 h + keep 48 h ➡ worst case **~72 h** ⬄ README "48 h" ➡ ops live ck + choice (keep 24 h ➡ max 48 h = README true) · README unchanged til then (M8 routes)
   - **nicht Ende-zu-Ende-verschlüsselt** · Stammtisch + Lesesaal = öffentlich für alle App-Leser:innen · Kreise = für Mitglieder
   - Moderation: ein Bot (Genosse Bot) sieht den Stammtisch und sperrt bei Flut · Meldungen sehen die Betreiber

## Löschen
⚙️ Mein Bereich ➡ **Konto löschen**: löscht deine Nachrichten (Kommentare, Kreis, Stammtisch), dann dein Konto. Wer sie schon geladen hat, kann eine Kopie haben.

## Deine Rechte
Auskunft, Berichtigung, Löschung, Einschränkung, Widerspruch, Beschwerde bei einer Aufsichtsbehörde (DSGVO Art. 15-21, 77). Kontakt: siehe § Verantwortlich (= Impressum)

## Keine
Werbung · Tracker · Analytics-SDK · Google-Dienste in der App · Weitergabe an Dritte.
