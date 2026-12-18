# Registro delle modifiche

## 5.0.0 · 18 dicembre 2026

- Aggiunte fusione e annessione con priorità alle scissioni e nessuna redistribuzione. Aggiornati preset 3 e 4, dimensioni 1150 × 760 e pannello di avanzamento.
- Arpeggio più rarefatto, aiuti con attacco morbido. Estesi i messaggi OSC. Usare entrambi i moduli V5. Dipendenze invariate.
- Inclusa presentazione Markdown. Rimossi anteprima e ascolto della versione precedente.
- Prove del motore economico su otto scenari e interventi nei preset 3 e 4. Verificati compilazione Processing 4.5.8, rendering fuori schermo degli otto preset, creazione del mixer e audio offline. Resta la prova live congiunta.


## 4.1.0 · 18 dicembre 2026

- Muri a bordi arrotondati con rilievo, ombra e cresta. B e X operano anche in pausa. Velocità massima da 2× a 4×.
- Aumentati guadagno e presenza delle voci. Limiter a 0,86, console visibile, waveform stereo, picchi in dBFS e avviso di superamento soglia. Aggiornato esempio audio. Nessuna nuova dipendenza. Usare i due script audio aggiornati insieme.
- Verificati preprocessore Processing, compilazione, comandi in pausa, incroci e limiti. Test offline SuperCollider su sequenza demo e stress sintetico con 18 voci. Picchi rispettivamente −4,49 e −1,31 dBFS. Verificato disegno della console fuori schermo. Da provare in tempo reale aggiornamento OSC, audio in sala e fluidità a 4×.

## 4.0.0 · 18 dicembre 2026

- Nuova cartella IdraV4. La V3 resta separata. Otto preset ordinati da First Contact a Delta. I numeri dei preset della V3 sono cambiati. Usa la configurazione inclusa.
- A e D si attivano alla pressione. Raggio 13, intensità 0,75, durata 900 passi, ultimi 300 in dissolvenza. Invariati consumo e costo energetico.
- Aumentati gli aiuti locali. Il rischio di razzia si abbassa in condizioni di abbondanza generale. Nessuna fiducia persistente. I preset impostano solo lo stato di partenza.
- Muri a mano libera a spessore fisso con anteprima e gomma per tratto. Rimosso il vincolo alle rette. Tasti + e − per il tempo, rotella per la lente e V per i vettori.
- Terreno a risoluzione piena con scala rame e turchese, antialiasing, scie curve, aure morbide. Rimossa la grana artificiale.
- Idra.scd con mixer a 16 canali, GUI opzionale e stampa dei livelli. Niente più impulsi di rumore per le razzie. Aggiunti aiuti sonori, nascita, movimento stereo e drone discreto. Il master resta udibile in STASIS.
- Stesse dipendenze della V3. Nuovo evento /stagnazione/aid. La quota migrante della voce è calcolata per singolo gruppo. Usare insieme Processing e SuperCollider della V4.
- Prove con Processing 4.5.8, preprocessor Java Mode, oscP5 locale e SuperCollider 3.14.1. Compilati sketch e sorgenti Java. Confrontati dopo reset, passo per passo per 1.200 passi su ciascun preset, acqua, degrado, agenti, ricchezza e vincoli. Controllati clic rapidi, impulsi opposti, persistenza, mura diagonali, incroci, gomma, limiti di velocità e lente. Disegno verificato fuori schermo.
- Suono verificato offline con sette SynthDef e una sequenza di messaggi di prova. Creati i controlli grafici in un test senza mostrare la finestra. Restano da verificare la sessione congiunta dal vivo, la sensibilità del trackpad, gli FPS sul proiettore e i livelli in sala.

## 3.0.0 · 17 dicembre 2026

- Aggiunti quattro preset con reset sullo scenario attivo. Nuovi parametri startPreset, listenRadius e prizePressure.
- Aggiunti onde per i gesti, marcatori di razzia e competizione per risorse abbondanti. Rimosso il pennello per muri a favore di segmenti con anteprima e gomma a oggetti.
- Aggiunto SoundLens per il mix spaziale. I sei valori state e i cinque valori voice mantengono il loro formato ma possono descrivere la zona ascoltata. Nuovi eventi add e drain.
- Nuovi accordo, arpeggio idraCurrent e transizione timbrica delle voci. Aggiornare entrambi i file SuperCollider. Dipendenze invariate. Conservato osc.send(msg, target).
- Aggiunti esempio audio e MODIFICHE_V3.md. Aggiornati README e guida esame.
- Verificati compilazione Java con core 3.3.7 e oscP5 2.0.4, avvio dei quattro scenari, incroci, gomma, reset e campionamento locale. Compilati sette SynthDef e renderizzati 18 secondi fuori linea. Resta da provare il collegamento interattivo con il dispositivo audio dell’installazione. I contatti e la percezione dei vicini restano approssimati presso le barriere.

## 2.0.1 · 17 dicembre 2026

- Corretto OscBridge.java per la firma send(OscPacket, NetAddress) dei laboratori. Messaggio prima della destinazione.
- Nessuna modifica alle dipendenze, ai gesti o al formato OSC. Aggiornate guida e istruzioni.
- Compilazione Java riuscita con oscP5 2.0.4 e core Processing 3.3.7. La libreria segnala la firma come deprecata. Non verificato il JAR locale dello sketchbook.

## 2.0.0 · 17 dicembre 2026

### Aggiunte
- Flock.java calcola con PVector separazione, allineamento e coesione, più fuga e ricerca dell’acqua. Legge al massimo 48 candidati per agente e pianifica prima dello spostamento.
- Migrazioni con lunghezze a legge di potenza troncata. Si cammina fino a esaurimento della distanza, ostacolo o ritorno in acqua sufficiente. Indicatore MIGRATING, tratto bianco ed evento migration.
- WorldGrid conserva il degrado locale. Il prelievo riduce la ricarica futura, il terreno umido recupera gradualmente. Nuovi segni cromatici e media SOIL STRESS.
- Nascite limitate a una per gruppo ogni 480 passi, con risorse sufficienti e costo energetico. Il figlio eredita parte dell’efficienza. Evento birth.
- Subordinazione fino a 420 passi dall’ultimo contatto qualificante. Pagamento ogni 30 passi, collegamento animato e allineamento dell’altezza musicale al creditore.
- SynthDef idraClan per gruppo con panoramica, quota di ricchezza e filtro pilotato dalla migrazione globale. Rilascio dopo tre secondi senza aggiornamenti.
- Modalità H estesa alla finestra, anteprima, guida di studio, istruzioni per agenti e registro versionato.

### Modifiche e rimozioni
- IdraV2.pde sostituisce il nome dello sketch nella nuova cartella. La versione 1 resta separata.
- Rimossi il movimento esclusivamente individuale e il tributo istantaneo per incontro. Le scissioni continuano a usare il Gini e il terzo meno ricco.
- Sostituita la codifica UDP manuale con oscP5 e netP5. Nuova dipendenza oscP5 2.0.4, porta locale listenPort 12000. Restano i sei float di /stagnazione/state. Nuovo /stagnazione/voice con ID, posizione orizzontale, quota, ID musicale e quota migrante. Gli ID OSC partono da zero, quelli a schermo da uno.
- Regimi tradotti in inglese. H nasconde anche il pannello, i marcatori evento e il mirino. I tasti restano compatibili. Il nuovo JSON aggiunge pesi, durata della siccità, distribuzione dei viaggi, usura, recupero, natalità e vincoli sociali. I campi mancanti hanno valori predefiniti.
- Nessuna dipendenza da Box2D, webcam o Python per eseguire il prototipo.

### Verifiche e limiti
- Compilati i moduli Java e il PDE racchiuso in PApplet con Processing core 3.3.7 e oscP5 2.0.4. Ricompilato il bridge dopo la sostituzione del metodo obsoleto.
- Prova mirata di 900 passi, seme 71, posizioni fuori dai muri e angoli finiti. Picco di migranti 11,875%. Osservati migration, raid, regime, split e tribute. Nessuna nascita osservata in questa prova. Anteprima fuori schermo al passo 900.
- SuperCollider 3.14.1 ha compilato lo script e serializzato sei SynthDef. Restano da provare l’ascolto dal vivo, l’integrazione completa nell’IDE, le prestazioni continuative e le nascite.
- Il rilevamento dei vicini usa la distanza e può percepire agenti oltre una barriera. La griglia blocca l’attraversamento. Ogni gruppo può avere un solo creditore. Il monopolio è ancora la quota massima di ricchezza. Non sono inclusi riconoscimento video, alleanze o ribellioni.

## 1.0.0 · Versione precedente

- Griglia idrica, agenti individuali, razzie, tributi immediati e scissioni. Cinque metriche con isteresi, comandi desktop, renderer cartografico e OSC manuale verso cinque SynthDef. Popolazione senza nascite. H nascondeva solo le metriche.


## 3.1.0 - 18 dicembre 2026

- Aggiunti aiuto energetico tra gruppi, aure per razzie, aiuto e subordinazione, legenda e anteprima Aure.png. Le traiettorie possono cambiare con i trasferimenti.
- Nessuna rimozione o nuova dipendenza. Comandi, configurazione e protocollo OSC invariati.
- Moduli Java compilati con core 4.5.8 e oscP5 locale. Verificati reset e 700 passi per scenario, disegno fuori schermo. Nessun test dal vivo di audio o prestazioni.
- Corretto il percorso dello sketch per leggere il JSON dalla cartella config accanto alla cartella dello sketch.
## 3.1.1 - 18 dicembre 2026

- Aggiunto audio/Start.scd con percorso relativo e aggiornate le istruzioni. Nessuna rimozione o nuova dipendenza. Verifica del caricamento relativo con sclang, senza ascolto dal vivo.

