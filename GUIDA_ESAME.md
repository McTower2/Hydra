# IDRA V5 · Guida all’esame

## Cosa dimostra l’opera

Il pubblico controlla il territorio. I singoli agenti decidono come muoversi in base all’acqua vicina, ai compagni e al proprio stato. L’esito collettivo dipende da chi raggiunge le risorse e da come le distribuisce. Una fonte può trattenere una popolazione in fuga e allo stesso tempo concentrare le razzie.

## Segui un clic

1. **IdraV5.pde** legge il mouse. In InputSystem.java, DesktopInputAdapter.press accoda un comando con la posizione normalizzata. Basta una pressione anche se il pulsante viene rilasciato prima del prossimo fotogramma.
2. **SimulationEngine.brush** converte il gesto in una perturbazione di WorldGrid. Ogni cella contiene una quantità d’acqua fra zero e uno. Pulse.apply modifica soprattutto il centro. All’esterno del raggio l’effetto diretto è nullo.
3. **WorldGrid.step** calcola diffusione, evaporazione, rigenerazione e pioggia. La sorgente o il drenaggio agiscono dopo lo scambio fra celle. A ogni passo la sorgente aggiunge al centro fino a 0,01575 e il drenaggio sottrae la stessa quantità. Il raggio è di 13 celle e gli ultimi 300 dei 900 passi smorzano l’effetto. Il terreno può conservare acqua dopo la scadenza.
4. **Flock.plan** combina i vettori Processing PVector di separazione, allineamento e coesione con la ricerca dell’acqua. Dopo 110 passi sotto la soglia 0,16 può iniziare un viaggio. La direzione ha una componente casuale. Quando l’acqua supera 0,34 il movimento migratorio si ferma.
5. **SimulationEngine.move** applica lo spostamento e preleva acqua. Le quantità dipendono da disponibilità, efficienza e riserve. Il parametro harvest resta 0,012. Ogni agente spende energia per sopravvivere.
6. **Renderer** converte l’acqua in una scala cromatica interpolata. Il rame indica scarsità e il turchese chiaro abbondanza. Le isolinee rappresentano livelli simili. Le scie mostrano il percorso recente. Il trattino bianco mostra la direzione di viaggio. L’etichetta riporta ID e numero di individui.

## Dall’incontro alla società

**SimulationEngine.encounter** cerca individui di gruppi diversi entro 2,35 celle. Se un gruppo supera il doppio della ricchezza dell’altro, il più debole può diventare tributario. Il vincolo dura fino a 420 passi dall’ultimo contatto qualificante e può cessare prima se il rapporto di forza si inverte. Ogni 30 passi il più ricco del gruppo subordinato paga al più povero del dominante. Il quadratino sul filo indica il beneficiario.

Fra gruppi senza un vincolo diretto, una risorsa preziosa circondata da scarsità alimenta la competizione. Quando c’è acqua quasi ovunque, il rischio cala. La razzia trasferisce fino a 0,09 di energia e ne disperde il 38%. Se non c’è razzia e l’acqua locale media vale almeno 0,30, due individui vivi con un divario energetico superiore a 0,11 possono aiutarsi. Uno cede 0,05 all’altro. Entrambi attendono 48 passi prima di un altro aiuto. Nessuna fiducia o memoria dei rapporti viene accumulata. Le aure mostrano un massimo di 48 tracce recenti. In un’area affollata i marcatori si fondono.

Ogni 480 passi il motore valuta al massimo una nascita per gruppo. Servono almeno 2,65 di energia e 0,26 di acqua. Il genitore mantiene il 60% dell’energia, il figlio riceve il 35%. La disuguaglianza interna può separare il terzo più povero del gruppo quando il Gini raggiunge 0,32 e il tempo minimo è trascorso. Questa regola rimane attiva in tutti gli scenari.

## Tempo e confronto

Scenarios.java stabilisce la distribuzione iniziale dell’acqua, le dimensioni, le energie e l’orientamento delle colonie. Gli incontri usano le stesse regole ovunque. SimulationEngine.reset ricrea il generatore con il seme 71. A parità di configurazione ed eseguibile, confronta lo stesso numero di passi. Il comando + aumenta i passi elaborati per secondo. Il tempo dei sintetizzatori segue invece il tempo reale. L’audio e la posizione del cursore non modificano il generatore casuale della simulazione.

MacroMetrics calcola SCARCITY dalla media dell’acqua, INEQUALITY dal massimo Gini interno, FRICTION dalle razzie recenti per agente, MONOPOLY dalla quota di energia della comunità più ricca, MIGRATING dai viaggiatori e SOIL STRESS dal degrado del suolo. HARMONY riduce l’acqua media in presenza di attrito, disuguaglianza e monopolio. Il regime è una lettura ritardata di queste misure. STASIS lascia udire il dominio e i tributi.

## I muri

In Walls.java ogni gesto possiede la propria lista di punti e una maschera delle celle coperte. Il tratto viene campionato almeno quattro volte per cella, anche fra due eventi del mouse molto distanti. Prima del rilascio si disegna soltanto l’anteprima. Al rilascio si aggiorna la griglia. Un contatore per cella permette di cancellare un muro senza aprire un buco in quello incrociato. La percezione dei vicini usa la distanza e può attraversare la barriera, mentre il passaggio fisico e la diffusione sono bloccati.

## Dalla simulazione alle casse

SoundLens attribuisce peso massimo al centro e zero al bordo. A metà raggio il peso è 0,75. La rotella cambia il raggio usato sia per il disegno sia per l’audio locale. Il pannello e L permettono di sentire il mix globale.

OscBridge pubblica con oscP5 ogni sei fotogrammi. Il prefisso è /stagnazione/. Il messaggio state trasporta scarsità, disuguaglianza, frizione, monopolio, armonia e pausa. voice porta ID, posizione orizzontale, presenza, ID musicale e quota in viaggio. Gli eventi portano posizione x, posizione y e intensità. Per ogni tipo si conserva l’ultimo evento. Le distanze minime in secondi in score limitano gli accumuli sonori.

| Ascolto | Come viene prodotto |
| --- | --- |
| Comunità e subordinazione | idraClan segue la posizione e scivola verso l’altezza del patrono. |
| Migrazione | La percentuale in viaggio per comunità apre un’armonica e muove il suono. L’evento migration attraversa parte del campo stereo. |
| Aiuto e nascita | aid avvia una quinta a 220 e 330 Hz. birth avvia una nota a 660 Hz con ottava leggera. |
| Conflitto | idraFriction avvicina e allontana due frequenze. Aumentano i battimenti. La singola razzia è un impulso grave attenuato. |
| Territorio | idraDrone modifica la componente armonica del fondo in funzione dell’acqua. Gli accordi e l’arpeggio reagiscono soprattutto alla tensione sociale. |
| Uscita | I canali ricevono guadagni su bus di controllo, poi idraMaster limita i picchi e sfuma durante pausa e perdita dei dati. |

## Riferimenti del corso e domande

Il [laboratorio Boid](https://github.com/mae-creative-pc/cpac_course_2026-27/blob/main/Labs/lab2_multiagent/solutions/boids_box2d/Boid.pde) introduce i vettori per il movimento collettivo. Nei materiali originali della V3 i laboratori su [Walker](https://github.com/mae-creative-pc/cpac_course_2026-27/blob/main/Labs/lab3_levy_grammar_api/solutions/random_walk_levy/Walker.pde) e [OSC](https://github.com/mae-creative-pc/cpac_course_2026-27/blob/main/Labs/lab3_levy_grammar_api/solutions/random_walk_levy/random_walk_levy.pde) sono il punto di partenza per i viaggi casuali e l’invio di messaggi. In IDRA sono specifici del progetto la griglia idrica, i tributi, la scissione, il campo d’ascolto e la mappatura musicale.

**Come dimostro che il pubblico ha avuto effetto?** Ripeto un preset e confronto popolazione, flussi e quote allo stesso tempo simulato.

**Come si distingue il monopolio dall’occupazione dello spazio?** Il primo misura una quota di energia. Una comunità compatta può essere dominante anche su un territorio ridotto.

**Perché due scontri vicini possono produrre una sola nota?** La selezione degli eventi e i limiti di frequenza proteggono la leggibilità del mix. Per studiare gli eventi si osserva il motore.

## 4.1 · Muri, tempo e monitor

Con P in pausa disegna una barriera curva con B, poi rimuovila con X. Gli agenti coperti vengono riposizionati subito e l’acqua sotto la barriera è eliminata. Il tempo resta fermo. Renderer.drawWall sovrappone ombra, bordi e cresta lungo un percorso arrotondato, mentre la simulazione mantiene la maschera delle celle. La velocità sale fino a 4× con + e torna a 1× con −.

In Voices.scd il master applica un guadagno fisso di 8 prima del limiter e dopo il fader. Peak misura ingresso e uscita. Il sintetizzatore idraScope legge una copia privata del master stereo limitato e registra 512 campioni per canale. Idra.scd recupera i campioni tramite OSC 20 volte al secondo e traccia le due curve. La console è attiva per default. Chiuderla libera il monitor e lascia suonare il progetto.

## 5.0 · Unione e dipendenza

Union.java controlla ogni sei passi la situazione di ciascuna coppia. Il bilancio di una comunità somma raccolta e tributi ricevuti e sottrae consumi e tributi pagati negli ultimi tre secondi. È una misura separata dalle riserve degli individui. Non è una cassa comune. I due ultimi aiuti in direzioni opposte e l’ultima razzia permettono di verificare le condizioni recenti senza un punteggio di fiducia.

La vicinanza richiede otto celle o meno e una linea libera. La fusione richiede più del 40% dei membri di entrambe le parti in prossimità, acqua media oltre il 55%, equilibrio economico e aiuti in entrambe le direzioni negli ultimi quattro secondi. Il Gini previsto si calcola combinando virtualmente le due liste ordinate per energia. Le razzie interrompono il progresso per almeno due secondi.

L’annessione richiede un patrono indipendente, con oltre il triplo della ricchezza e maggiore ricchezza media per individuo. Servono almeno sei pagamenti, bilancio del tributario negativo, almeno il 15% della colonia vicina al patrono e meno del 25% di migranti per gruppo. Una rottura del vincolo azzera i pagamenti conteggiati per quella coppia.

Il processo avanza per 10 secondi favorevoli nella fusione, 15 nell’annessione. Se le condizioni decadono il progresso arretra a velocità doppia. Viene favorito il processo più avanzato e a parità si usano gli ID. La coppia appena separata attende 15 secondi prima di avviare un ricongiungimento. Dopo un’unione passano almeno 10 secondi prima di una nuova trasformazione.

OSC aggiunge alla voce l’identità musicale di destinazione e la quota di convergenza. retire rilascia la voce scomparsa. merge e annex hanno timbri distinti. L’arpeggio combina 13 altezze con 9 intervalli temporali. L’aiuto fa crescere le due note insieme in 650 ms.
