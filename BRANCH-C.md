# Hoshizora — branch c

Creata il 2027-01-01 su richiesta di Giovk in questa chat laterale: «facciamo la branch c qui».

## Scopo
App hub informazioni del Discord Hoshizora. Base di partenza: branch b attuale della Checklist Arcani (stile vetro Hoshizora, checklist completa, updater GitHub Releases preparato ma non ancora collegato a un repository).

## Separazione
- **Normale:** `~/workspace/android-build/checklist-arcani/` — non modificare da qui.
- **Branch b:** `~/workspace/android-build/checklist-arcani-1.7.0-b/` — non modificare da qui; resta la checklist ridisegnata in vetro.
- **Branch c:** `~/workspace/android-build/hoshizora-hub-branch-c/` — hub Hoshizora, lavorata in questa chat.
- Output APK previsto: `~/workspace/your_files/hoshizora-hub-branch-c/`.

## Sezioni previste
1. Home Hoshizora: nome, «Verso le stelle, insieme», pulsante Entra nel Discord, novità in evidenza, mini progresso arcani.
2. Discord: invito, canali principali, come iniziare e ruoli.
3. Clan Warframe: informazioni oneste sul clan e iscrizione con nickname in gioco + screenshot per verifica staff.
4. Eventi e giveaway: stato attuale e regole complete quando un giveaway è attivo.
5. Video e social: TikTok, Instagram, Linktree, serie Storia e guide.
6. Checklist Arcani: sezione interna completa, se Giovk conferma di mantenerla.
7. App: note di rilascio, controllo aggiornamenti GitHub Releases, tutorial.

## Da decidere prima della prima APK
- Package separato (app Hoshizora a sé, convive con checklist/branch b, dati arcani separati; consigliato) oppure stesso package della checklist (si installa sopra la branch b conservando i dati, ma la sostituisce sul telefono).
- Nome visibile: «Hoshizora» consigliato.
- Numerazione iniziale: `1.0.0-c` se app separata; da concordare se stesso package.

## Stato
- 2027-01-01: branch c creata copiando la base branch b, senza compilare APK e senza modificare normale o branch b. In attesa della scelta sul package.

## Aggiornamento 2027-01-01
- Decisioni applicate: package separato `com.giovk.hoshizora`, nome visibile «Hoshizora», versione iniziale `1.0.0-c`.
- Home hub Discord con membri online/totali da invito pubblico senza token; Checklist Arcani nel menu.
- Android tutta in Java e APK; versione Apple prevista più avanti.
- Repository GitHub pubblica `Giovk/Hoshizora-Hub`, branch `branch-c`.
- 13 file di testo caricati nel commit `10b09c1f5c2e9b552e0b0aebe42d65bc0d6b9d4d`; 11 immagini (sfondo e icone) aggiunte da GitHub web il 2027-01-01.
- Repository resa pubblica il 2027-01-01 su richiesta di Giovk; aggiornamenti GitHub Releases attivi da `Giovk/Hoshizora-Hub`, controllo a ogni apertura e popup solo se disponibile una versione più recente; popup di ringraziamento alla prima apertura dopo l’aggiornamento; installazione automatica dopo conferma utente quando Android lo consente (PackageInstaller, Android 12+).
- APK update `1.0.1-c` (versionCode 2) compilata e consegnata il 2027-01-01 con sfondo e icone.
