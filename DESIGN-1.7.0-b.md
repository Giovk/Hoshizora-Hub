# Branch 1.7.0-b — direzione design data da Giovk il 2027-01-01

Lista di Giovk, testuale:
1. Gerarchia visiva: il numero che ti serve per primo, in grande
2. Griglia da 8 punti: tutto respira
3. Scala dei caratteri: da 12 grandezze diverse a 4
4. Immagine a tutto schermo: ti mette dietro l'aereo
5. Vetro a strati: i dettagli galleggiano sopra
6. Luce ambiente: sembra il posto vicino al finestrino

## Audit della 1.7.0 (punto di partenza branch)
- Grandezze testo nel codice: 11 diverse (11, 12, 13, 14, 15, 16, 18, 20, 22, 24, 28).
- Spaziature/padding/margini: molti valori fuori griglia 8 (2, 3, 4, 5, 6, 10, 12, 13, 14, 18, 20, 22, 44, 50, 52, 60 dp).
- Sfondo: blu notte piatto; schede opache con bordo oro; numero di progresso piccolo e mescolato a una riga di testo con altri 4 dati.

## Traduzione proposta per la Checklist Arcani (da confermare col «vai»)
1. **Numero eroe:** in alto, in grande, gli arcani completi (es. `95/179`), con sotto in piccolo posseduti, copie e percentuale. In ogni scheda, copie/rango leggibili a colpo d'occhio prima dei controlli.
2. **Griglia 8 pt:** padding, margini e distanze solo multipli di 8 (8/16/24/32); bersagli touch da 48 dp.
3. **4 grandezze testo:** 40 (numero eroe), 20 (titoli e nomi arcani), 16 (testo e controlli), 12 (etichette e dettagli). Niente altre misure.
4. **Immagine a tutto schermo:** niente aereo (correzione esplicita di Giovk il 2027-01-01: «a me non mettere l'aereo metti altro»). Altro scelto: lo sfondo ufficiale Hoshizora (`~/workspace/brand/hoshizora/sfondo.jpg`, 1080×1920, pattern blu notte/oro) a tutto schermo dietro tutto, fortemente attenuato/scurito per la leggibilità, senza ridisegnare il marchio.
5. **Vetro a strati:** ricerca, filtri, schede, menu e popup come pannelli di vetro semitrasparenti con bordo luminoso sottile, galleggianti sullo sfondo.
6. **Luce ambiente:** non deve per forza essere un finestrino (precisazione di Giovk il 2027-01-01). Luce diffusa morbida in stile Hoshizora: alone dorato soffuso e luce stellare blu sopra lo sfondo, riflessi delicati sui bordi del vetro, niente neon piatto e nessuna forma di finestrino.

Funzioni, dati, catalogo 179 e salvataggi invariati. Solo branch b: la 1.7.0 normale non si tocca.
Prima della prima APK b resta da scegliere: stesso package (aggiorna la normale conservando i dati) o package separato (coesistono, dati separati).

## Applicazione
- 2027-01-01: «vai» di Giovk con stesso package. Implementata e compilata come v1.7.0-b. Audit codice dopo: grandezze testo 12/16/20/40 (4), dp solo multipli di 8 (8/16/24/48/64) a parte lo stroke da 1dp. In attesa di screenshot/prova di Giovk.
