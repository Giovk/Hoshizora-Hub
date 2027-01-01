# Hoshizora

App Android tutta in Java per la community Hoshizora, hub italiano Warframe.

## Funzioni

- Home hub con informazioni del Discord Hoshizora.
- Membri online e membri totali letti dall’invito Discord pubblico, senza token dentro l’app.
- Checklist Arcani Warframe nel menu laterale: 179 arcani, ricerca, filtri, copie, rango, importa ed esporta JSON.
- Sezioni clan Warframe, eventi e giveaway, video e social.
- Aggiornamenti Android tramite GitHub Releases della repository pubblica `Giovk/Hoshizora-Hub`: controllo a ogni apertura e popup solo se è disponibile una versione più recente; alla prima apertura dopo l’aggiornamento appare un popup di ringraziamento; dopo la conferma dell’utente l’installazione è automatica quando Android lo consente.

## Branch

Questa è la **branch c**: app Hoshizora separata, package `com.giovk.hoshizora`, versione iniziale `1.0.0-c`.
La Checklist Arcani normale e la branch b restano progetti separati.

## Build Android

La build locale usa Android SDK/JDK e una chiave di firma privata non inclusa nella repository.
Chiave, password, APK compilati e cartella `build/` sono esclusi da Git.

## Apple

Versione iOS prevista più avanti, separata dal progetto Android Java.
