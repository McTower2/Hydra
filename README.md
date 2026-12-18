# IDRA 05 · Stagnazione

**Chi ricava potere dall’acqua che aggiungi?** Osserva un primo passaggio, riparti con 0 e confrontalo con un secondo passaggio in cui intervieni una volta sola.

[Otto esperimenti](PRESET.md) · [Guida al codice](GUIDA_ESAME.md) · [Presentation](IDRA-Presentation.md)


## Avvio

1. Estrai lo ZIP mantenendo affiancate le cartelle IdraV5, audio e config. Apri Processing 4 in Java Mode con oscP5 2.0.4 e netP5 inclusa. Il progetto usa JAVA2D.
2. In SuperCollider apri audio/Start.scd dal disco e premi Ctrl+Invio sulla riga. Attendi “IDRA ready on UDP 57120”. Lascia vicini i tre file .scd. Se un’altra sessione occupa 57120, chiudila o allinea port in config/simulation_config.json con la porta indicata.
3. Apri IdraV5/IdraV5.pde e premi Run. La porta locale 12000 deve essere libera. Il suono entra quando Processing invia lo stato. Per sentire subito tutte le comunità premi L. La lente può essere sopra una zona disabitata.
4. Per terminare ferma lo sketch ed esegui `~idraStop.value;` in SuperCollider. In mancanza di dati il master sfuma dopo quattro secondi.

## Comandi

Seleziona A, D, B, X o F e usa il tasto sinistro sulla mappa. La simulazione parte a 1×. Un secondo simulato contiene 60 passi.

| Gesto | Risultato immediato | Cosa osservare e limiti |
| --- | --- | --- |
| 1–8 / 0 | Cambia scenario / ripete quello corrente | Si azzerano tempo, interventi, velocità e raggio. Stessa sequenza a parità di passi e configurazione. |
| A / D | Un clic crea una sorgente / un drenaggio di raggio 13 celle. Onde in espansione / contrazione e suono ascendente / discendente | 75 punti percentuali al centro, entro 0–100%. Agisce per 15 secondi simulati, sfumando negli ultimi 5. Un clic entro circa 7 celle sostituisce la sorgente precedente. Massimo 32 interventi attivi. Sui muri il gesto è ignorato. |
| B | Trascina per disegnare e rilascia per costruire | L’anteprima non blocca il passaggio. Il muro finito blocca acqua e agenti. Chi è coperto si sposta nella cella libera più vicina. Limite di 256 tratti. Non si può coprire tutta la mappa. |
| X | Evidenzia in rosso il tratto vicino e cancellalo con un clic | Restano i muri incrociati. A pari distanza prevale il più recente. L’acqua rientra gradualmente. |
| F | Crea una comunità e una nota. Tenendo premuto ripete ogni 45 fotogrammi | Possibili nuove alleanze di fatto o competizione. Non opera sui muri o oltre i limiti di gruppi e agenti. |
| R | Pioggia per 4 secondi simulati, con una nota tenue | Può rinviare la partenza di un gruppo. Ripremere rinnova la pioggia. |
| + / − | Passi di 0,25× tra 1× e 4× | La simulazione accelera mantenendo le stesse regole. A 4× una sorgente dura 3,75 secondi reali se il computer regge il ritmo. |
| L / rotella o scroll a due dita | Alterna mix locale e globale / cambia raggio fra 4 e 36 celle | Il cerchio tratteggiato indica l’ascolto locale. Il cerchio continuo indica lo strumento. Sul pannello si sente il globale. La rotella non modifica gli strumenti. |
| H / V | Nasconde il pannello / mostra i vettori dell’acqua | I vettori sono spenti all’avvio. Le aure restano visibili anche in modalità installazione. |
| P | Ferma il tempo ma permette B e X, il suono sfuma | Premi di nuovo per proseguire. |

## Regolare il suono

All’inizio di **audio/Idra.scd** cambia una sola riga in `var showMixingConsoleGUI = true;`, salva e riesegui Start.scd. Di default è true. Parti con un volume di ascolto prudente. La console ha 16 canali fra −60 dB (mute) e +6 dB. Abbassa master prima di provare in sala.

1. Regola i cursori dal vivo. Per isolare un fenomeno usa i preset 3, 4 e 7.
2. Premi **Print settings to Post window**. Sostituisci l’intero blocco `var levels = (...);` iniziale con quello stampato. I cursori da soli non salvano sul disco.
3. Rimetti il flag a false, salva e riesegui Start.scd. Chiudere la console lascia il suono attivo.

In alternativa valuta `~setVolume.(\conflict, -18);`, `~mute.(\raid);` o `~printMix.value;`. I valori stampati rappresentano il mix effettivo. Dopo un intervento da codice i cursori si riallineano al successivo caricamento dei valori salvati.


### Monitor stereo della 4.1

Le forme d’onda L e R sono prese dopo il limiter. Le linee color rame indicano la soglia. PRE mostra il picco di ingresso al limiter, OUT i due picchi di uscita e HOLD il massimo di uscita dal precedente reset. Reset peak hold azzera solo la misura. Se LIMITER resta rosso abbassa il master o la voce più forte. Il limiter limita i picchi dei campioni del mix IDRA a circa −1,31 dBFS. Non misura i picchi intersample né protegge altri suoni sommati dal sistema.

## Leggere una transizione

MERGE crea una nuova fazione. ANNEX conserva l’identità di chi riceve il tributo. La barra indica il processo più avanzato. Un arco verde o dorato compare al 25%. Oltre il 50% cambiano colore e suono. RECEDING indica che il processo sta regredendo. Il grigio segnala la regressione. La scissione ha la precedenza. Le transizioni non redistribuiscono riserve.

Per una dimostrazione apri PRESET.md. I diagrammi di IDRA-Presentation.md richiedono un lettore Markdown con Mermaid.
