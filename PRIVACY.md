# Informativa sulla privacy — Fretboard Studio

**Ultimo aggiornamento: 21 dicembre 2026**

Fretboard Studio (`com.dedio.fretboardstudio`) è un'applicazione per lo studio della teoria musicale applicata alla chitarra. La presente informativa spiega come l'app tratta i dati personali.

## 1. Titolare del trattamento

Il titolare del trattamento è lo sviluppatore dell'applicazione:

**Nome:** Alfredo Di Marco  
**Email di contatto:** dedio7@gmail.com

> Sostituisci i campi tra parentesi quadre prima di pubblicare l'URL della privacy policy.

## 2. Ambito

Questa informativa si applica esclusivamente all'installazione e all'utilizzo di Fretboard Studio su dispositivi Android.

## 3. Dati personali raccolti

**Fretboard Studio non raccoglie alcun dato personale.**

L'app non richiede:

- account o accesso;
- nome, email, numero di telefono o data di nascita;
- posizione geografica;
- contatti, foto, file o microfono;
- identificatori pubblicitari o identificatori di dispositivo.

Tutte le funzioni di studio — scale, modi, pentatoniche, triadi, accordi, cerchio delle quinte, metronomo, temi e impostazioni linguistiche — funzionano localmente sul dispositivo.

L'eventuale sblocco **Pro** è un acquisto una tantum gestito da Google Play. Google tratta pagamento, account Google, ricevuta e ordine: l'app non riceve né salva email, dati della carta, identificatori dell'account Google o order ID. Per riconoscere l'acquisto l'app conserva solo un **token d'acquisto opaco** nei propri file privati; per la transizione storica legge localmente `firstInstallTime`, senza inviarlo a nessuno.

## 4. Dati condivisi con terze parti

**Nessun dato viene condiviso con terze parti.**

L'unico servizio esterno coinvolto è **Google Play Billing**, usato esclusivamente per mostrare il prezzo fornito da Play, avviare l'acquisto e verificare lo stato Pro. È soggetto ai termini e all'informativa di Google.

L'app non integra:

- servizi di analytics;
- reti pubblicitarie;
- servizi di crash reporting;
- sistemi di autenticazione esterni;
- tracker o SDK di profilazione;
- backend propri o server di verifica acquisti.

## 5. Dati salvati sul dispositivo

L'app salva sul dispositivo, nelle `SharedPreferences` private dell'applicazione:

- i **preset di accordi** creati o modificati dall'utente (`fretboard_presets_prefs`);
- le **impostazioni dell'interfaccia** (`fretboard_settings_prefs`): lingua, nomenclatura delle note, tema visivo, accordatura, etichetta dei punti sul manico, visualizzazione di tutte le note dell'accordatura, evidenziazione della tonica, orientamento mancino del manico e impostazioni del metronomo (BPM, metro, accento, visibilità e pannello dei controlli);
- lo **stato Pro** (`fretboard_pro_prefs`), in file separato: flag legacy, flag acquistato/in attesa, token d'acquisto opaco e token già confermati a Play. Il prezzo non viene salvato: viene sempre letto da Google Play.

Questi dati restano esclusivamente sul dispositivo e non vengono inviati a server né condivisi con terze parti. Alla prima installazione la lingua predefinita è l'inglese; la scelta dell'utente viene poi mantenuta tra i riavvii.

Le selezioni di studio correnti — scala, tonalità, accordo selezionato, sequenza in corso e riproduzione del metronomo — restano in memoria per la durata della sessione e non vengono persistite.

Il backup automatico di Android e il trasferimento dispositivo-dispositivo sono esclusi tramite regole dedicate (`backup_rules.xml` e `data_extraction_rules.xml`): preset, impostazioni e stato Pro non vengono inclusi in backup cloud o trasferimenti. L'utente può eliminare i propri preset dall'interfaccia dell'app; disinstallando l'app, i dati vengono rimossi dal dispositivo.

## 6. Autorizzazioni Android

L'app **non richiede autorizzazioni Android "dangerous"** e non chiede nulla all'utente a runtime. Il manifest finale dichiara solo:

- `com.android.vending.BILLING`, autorizzazione normale necessaria a Google Play per l'acquisto una tantum;
- `com.dedio.fretboardstudio.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, autorizzazione normale generata da AndroidX per i receiver interni.

Le autorizzazioni `INTERNET` e `ACCESS_NETWORK_STATE` che la libreria Billing aggiunge transitivamente sono state **rimosse esplicitamente**: l'app non apre socket propri. Le funzioni di studio funzionano offline; per acquistare o ripristinare Pro serve il servizio Google Play.

## 7. Minori

L'app non è rivolta a bambini di età inferiore ai 13 anni e non raccoglie consapevolmente dati di minori.

## 8. Cookie e tecnologie simili

L'app non utilizza cookie, pixel o tecnologie simili, perché non include contenuti web né servizi remoti.

## 9. Modifiche a questa informativa

Eventuali modifiche verranno pubblicate aggiornando la data in cima a questo documento. Poiché l'app non raccoglie dati, le modifiche non riguarderanno trattamenti di dati personali preesistenti.

## 10. Contatti

Per domande o richieste relative alla privacy, scrivi a: **dedio7@gmail.com**.

---

# English version — Privacy Policy

**Last updated: 21 December 2026**

Fretboard Studio (`com.dedio.fretboardstudio`) is a music-theory app for guitar players. This policy explains how the app handles personal data.

## 1. Data controller

The data controller is the developer of the application:

**Name:** [insert name or company name]  
**Contact email:** [insert public email address]

> Replace the placeholders before publishing the privacy policy URL.

## 2. Scope

This policy applies only to the installation and use of Fretboard Studio on Android devices.

## 3. Personal data collected

**Fretboard Studio does not collect any personal data.**

The app does not require:

- an account or login;
- name, email, phone number or date of birth;
- location;
- contacts, photos, files or microphone access;
- advertising IDs or device identifiers.

All study features — scales, modes, pentatonic patterns, triads, chords, circle of fifths, metronome, themes and language settings — work locally on the device.

The optional **Pro** unlock is a one-time purchase handled by Google Play. Google processes payment, Google account, receipt and order: the app never receives or stores an email address, card details, Google account identifier or order ID. To recognise the purchase, the app stores only an **opaque purchase token** in its private files. For the legacy transition it reads `firstInstallTime` locally and never sends it anywhere.

## 4. Data shared with third parties

**No data is shared with third parties.**

The only external service involved is **Google Play Billing**, used solely to show the price provided by Play, start the purchase and check Pro status. It is governed by Google's terms and privacy notice.

The app does not include:

- analytics services;
- advertising networks;
- crash reporting services;
- external authentication providers;
- tracking or profiling SDKs;
- proprietary backends or purchase-verification servers.

## 5. Data stored on the device

The app stores on the device, in its private `SharedPreferences`:

- **chord presets** created or edited by the user (`fretboard_presets_prefs`);
- **interface settings** (`fretboard_settings_prefs`): language, note naming, visual theme, tuning, fretboard dot labels, display of all tuning notes, tonic highlight, left-handed fretboard orientation and metronome settings (BPM, meter, accent, visibility and controls panel);
- **Pro status** (`fretboard_pro_prefs`), in a separate file: legacy flag, purchased/pending flags, opaque purchase token and tokens already acknowledged to Play. The price is never stored: it is always read from Google Play.

This data stays on the device only and is never sent to a server or shared with third parties. On a fresh install the default language is English; the user's choice is then kept across restarts.

Current study selections — scale, key, selected chord, active sequence and metronome playback — are kept in memory for the current session and are not persisted.

Android Auto Backup and device-to-device transfer are disabled through dedicated rules (`backup_rules.xml` and `data_extraction_rules.xml`): presets, settings and Pro status are not included in cloud backups or transfers. Users can delete their presets in the app; uninstalling the app removes the data from the device.

## 6. Android permissions

The app **requests no "dangerous" Android permissions** and asks for nothing at runtime. The final manifest declares only:

- `com.android.vending.BILLING`, a normal permission required by Google Play for the one-time purchase;
- `com.dedio.fretboardstudio.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, a normal AndroidX-generated permission for internal receivers.

The `INTERNET` and `ACCESS_NETWORK_STATE` permissions added transitively by the Billing library are **explicitly removed**: the app opens no sockets of its own. Study features work offline; buying or restoring Pro requires the Google Play service.

## 7. Children

The app is not directed at children under 13 and does not knowingly collect data from children.

## 8. Cookies and similar technologies

The app does not use cookies, pixels or similar technologies because it contains no web content or remote services.

## 9. Changes to this policy

Any changes will be published by updating the date at the top of this document. Since the app does not collect data, changes will not affect any previously collected personal data.

## 10. Contact

For privacy questions or requests, write to: **[insert public email address]**.
