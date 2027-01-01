# Hoshizora 🌠

App Android tutta in Java per la community **Hoshizora**, hub italiano Warframe:
*«Verso le stelle, insieme»*.

Questa repository è il progetto dell'app e la sua branch principale è **`main`**:
è qui che viene aggiornato tutto, codice e release.

⬇️ **Scarica l'ultima versione:** https://github.com/Giovk/Hoshizora-Hub/releases/latest

## Cosa fa l'app

- **Home hub Discord** — membri online e membri totali del server Hoshizora in
  grande, letti dall'invito Discord pubblico (senza token dentro l'app, con
  ultimo dato salvato se Discord non risponde), pulsante per entrare nel server.
- **Clan Warframe** — informazioni sul clan Hoshizora e come entrare.
- **Eventi e giveaway** — annunci della community, con rimando al Discord.
- **Video e social** — un unico pulsante Linktree con tutti i canali Hoshizora.
- **Checklist Arcani Warframe** — nel menu laterale, nella sua sezione
  **ARCANI** insieme al Tutorial: 179 arcani con ricerca, filtri per tipo e
  stato, copie e rango, informazioni su effetto e provenienza, salvataggio
  locale e importa/esporta dati in JSON.

## Menu

- **HOSHIZORA** — Home Discord
- **ARCANI** — Checklist Arcani, Tutorial Arcani
- **COMMUNITY** — Discord Hoshizora
- **I TUOI DATI** — Importa dati, Esporta dati
- **APP** — Note di rilascio, Controlla aggiornamenti, Come aggiornare l'app

## Aggiornamenti

L'app si aggiorna da sola tramite le **GitHub Releases** di questa repository:

- a ogni apertura controlla se esiste una versione più recente e mostra un
  popup solo se c'è un aggiornamento;
- prima di aggiornare avvisa dell'autorizzazione Android che permette a
  un'app di installarne altre: se non è ancora attiva, manda nelle
  impostazioni per darla e poi ricorda di riavviare l'app oppure di cercare
  di nuovo l'aggiornamento dal menu con «Controlla aggiornamenti»;
- durante l'installazione Google Play Protect potrebbe chiedere la verifica
  dell'app («Analisi dell'app consigliata»): basta premere «Analizza l'app»,
  è il controllo normale per le app fuori dal Play Store;
- dopo la conferma, download e installazione sono automatici quando Android
  lo consente;
- alla prima apertura dopo un aggiornamento, un popup ringrazia l'utente;
  i dati restano sempre salvati.

Le istruzioni complete si possono rileggere in qualsiasi momento nel menu,
alla voce **«Come aggiornare l'app»**.

## Installazione

È un file **APK Android**: al primo avvio il telefono potrebbe chiedere il
permesso di installare l'app e Play Protect potrebbe proporre l'analisi
dell'app (vedi sopra). La versione Apple/iOS è prevista più avanti, come
progetto separato.

## Dettagli tecnici

- Package: `com.giovk.hoshizora` — app separata dalla Checklist Arcani
  normale e dalla branch b, con cui può convivere sullo stesso telefono.
- Versione attuale: **1.0.9-c** (serie `-c`).
- Codice Java in `src/com/giovk/hoshizora/MainActivity.java`, risorse in
  `res/` (sfondo e icone Hoshizora inclusi).
- Nessun token Discord o GitHub dentro l'app: i conteggi membri arrivano
  dall'invito pubblico e gli aggiornamenti dalle release pubbliche.
- La build locale usa Android SDK/JDK e una chiave di firma privata **non**
  inclusa nella repository: chiave, password, APK compilati e cartella
  `build/` sono esclusi da Git tramite `.gitignore`.

## Community

- Discord: https://discord.gg/buufpFS
- Linktree: https://linktr.ee/Hoshizora_Community
