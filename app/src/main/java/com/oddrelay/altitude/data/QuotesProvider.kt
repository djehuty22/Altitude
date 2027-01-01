package com.oddrelay.altitude.data

data class VerifiedQuote(
    val text: String,
    val author: String,
    val source: String
)

/**
 * Bibliothèque de 160 citations pour Altitude.
 *
 * ATTENTION :
 * Certaines attributions et traductions libres
 * doivent encore être vérifiées avant publication.
 */
object QuotesProvider {

    val quotes: List<VerifiedQuote> = listOf(
        VerifiedQuote(
            "Ce n'est pas la montagne que nous conquérons, mais nous-mêmes.",
            "Edmund Hillary",
            "Alpiniste, première ascension de l'Everest (1953)"
        ),
        VerifiedQuote(
            "Cela semble toujours impossible jusqu'à ce qu'on le fasse.",
            "Nelson Mandela",
            "Discours public"
        ),
        VerifiedQuote(
            "Un voyage de mille lieues commence toujours par un premier pas.",
            "Lao Tseu",
            "Tao Te King, chap. 64"
        ),
        VerifiedQuote(
            "Ce n'est pas parce que les choses sont difficiles que nous n'osons pas, c'est parce que nous n'osons pas qu'elles sont difficiles.",
            "Sénèque",
            "Lettres à Lucilius, CIV"
        ),
        VerifiedQuote(
            "Fais de ta vie un rêve, et d'un rêve, une réalité.",
            "Antoine de Saint-Exupéry",
            "Correspondance"
        ),
        VerifiedQuote(
            "Dans la vie, rien n'est à craindre, tout est à comprendre.",
            "Marie Curie",
            "Attribution classique de sa biographie"
        ),
        VerifiedQuote(
            "Celui qui déplace une montagne commence par déplacer de petites pierres.",
            "Confucius",
            "Entretiens / pensée classique"
        ),
        VerifiedQuote(
            "Les montagnes ne sont pas justes ou injustes, elles sont simplement dangereuses.",
            "Reinhold Messner",
            "Alpiniste, premier à gravir les 14 sommets de 8 000 m"
        ),
        VerifiedQuote(
            "Au milieu de l'hiver, j'ai découvert en moi un invincible été.",
            "Albert Camus",
            "Retour à Tipasa (1954)"
        ),
        VerifiedQuote(
            "Nous promettons selon nos espérances, et nous tenons selon nos craintes.",
            "La Rochefoucauld",
            "Maximes, 38"
        ),
        VerifiedQuote(
            "Il n'y a point d'accidents si malheureux dont les habiles gens ne tirent quelque avantage.",
            "La Rochefoucauld",
            "Maximes, 59"
        ),
        VerifiedQuote(
            "Nous sommes ce que nous faisons de manière répétée. L'excellence n'est donc pas un acte, mais une habitude.",
            "Will Durant",
            "Histoire de la philosophie (résumant Aristote)"
        ),
        VerifiedQuote(
            "L'obstacle qu'il rencontre lui devient une matière à s'exercer.",
            "Marc Aurèle",
            "Pensées pour moi-même, IV, 1 — trad. Barthélemy-Saint-Hilaire, 1876"
        ),
        VerifiedQuote(
            "Ne fais jamais quoi que ce soit à la légère ; règle tes actes d'après la réflexion.",
            "Marc Aurèle",
            "Pensées pour moi-même, IV, 2 — traduction modernisée"
        ),
        VerifiedQuote(
            "Nulle part l'homme ne peut trouver une retraite plus sereine que dans son âme.",
            "Marc Aurèle",
            "Pensées pour moi-même, IV, 3 — extrait modernisé"
        ),
        VerifiedQuote(
            "Les troubles ne viennent que de l'idée toute intérieure que nous nous en faisons.",
            "Marc Aurèle",
            "Pensées pour moi-même, IV, 3 — trad. Barthélemy-Saint-Hilaire, 1876"
        ),
        VerifiedQuote(
            "Toutes ces choses que tu vois vont changer dans un instant.",
            "Marc Aurèle",
            "Pensées pour moi-même, IV, 3 — trad. Barthélemy-Saint-Hilaire, 1876"
        ),
        VerifiedQuote(
            "Le monde n'est qu'une transformation perpétuelle.",
            "Marc Aurèle",
            "Pensées pour moi-même, IV, 3 — trad. Barthélemy-Saint-Hilaire, 1876"
        ),
        VerifiedQuote(
            "Supprime l'idée que tu t'es faite, et tu supprimes aussi ta plainte.",
            "Marc Aurèle",
            "Pensées pour moi-même, IV, 7 — extrait modernisé"
        ),
        VerifiedQuote(
            "As-tu la raison en partage ? Alors, pourquoi n'en uses-tu pas ?",
            "Marc Aurèle",
            "Pensées pour moi-même, IV, 13 — traduction modernisée"
        ),
        VerifiedQuote(
            "Parmi les choses, les unes dépendent de nous, les autres n'en dépendent pas.",
            "Épictète",
            "Manuel, § 1 — trad. Jean-Marie Guyau, 1875"
        ),
        VerifiedQuote(
            "Ce ne sont pas les événements qui troublent les hommes, mais leurs jugements sur ces événements.",
            "Épictète",
            "Manuel, § 5 — traduction modernisée"
        ),
        VerifiedQuote(
            "Ne cherche pas à ce que les événements arrivent comme tu le souhaites ; souhaite-les tels qu'ils arrivent.",
            "Épictète",
            "Manuel, § 8 — traduction modernisée"
        ),
        VerifiedQuote(
            "Ne dis jamais : « J'ai perdu cela », mais : « Je l'ai rendu ».",
            "Épictète",
            "Manuel, § 11 — trad. Jean-Marie Guyau, 1875"
        ),
        VerifiedQuote(
            "À ce prix s'achète l'impassibilité ; à ce prix, l'imperturbabilité.",
            "Épictète",
            "Manuel, § 12 — trad. Jean-Marie Guyau, 1875"
        ),
        VerifiedQuote(
            "Veux-tu avancer dans la sagesse ? Accepte de passer pour fou et imbécile.",
            "Épictète",
            "Manuel, § 13 — extrait modernisé"
        ),
        VerifiedQuote(
            "Ce n'est pas celui qui nous injurie qui nous outrage, mais notre jugement qu'il nous outrage.",
            "Épictète",
            "Manuel, § 20 — trad. Jean-Marie Guyau, 1875, modernisée"
        ),
        VerifiedQuote(
            "Tu peux être invincible si tu ne descends au combat que lorsqu'il est en ton pouvoir de vaincre.",
            "Épictète",
            "Manuel, § 19 — trad. Jean-Marie Guyau, 1875, modernisée"
        ),
        VerifiedQuote(
            "Suis ton plan, cher Lucilius ; reprends possession de toi-même.",
            "Sénèque",
            "Lettres à Lucilius, lettre I — trad. Joseph Baillard, 1914"
        ),
        VerifiedQuote(
            "Tandis qu'on l'ajourne, la vie passe.",
            "Sénèque",
            "Lettres à Lucilius, lettre I — trad. Joseph Baillard, 1914"
        ),
        VerifiedQuote(
            "Tout le reste est d'emprunt ; le temps seul est notre bien.",
            "Sénèque",
            "Lettres à Lucilius, lettre I — trad. Joseph Baillard, 1914"
        ),
        VerifiedQuote(
            "Le premier signe d'une âme bien réglée est de se fixer, de séjourner avec soi.",
            "Sénèque",
            "Lettres à Lucilius, lettre II — trad. Joseph Baillard, 1914"
        ),
        VerifiedQuote(
            "C'est n'être nulle part que d'être partout.",
            "Sénèque",
            "Lettres à Lucilius, lettre II — trad. Joseph Baillard, 1914"
        ),
        VerifiedQuote(
            "Rendons-nous la pauvreté familière.",
            "Sénèque",
            "Lettres à Lucilius, lettre XVIII — trad. Joseph Baillard, 1914"
        ),
        VerifiedQuote(
            "Je veux que jamais la joie ne t'abandonne. Je veux qu'elle naisse en toi-même.",
            "Sénèque",
            "Lettres à Lucilius, lettre XXIII — trad. Joseph Baillard, 1914"
        ),
        VerifiedQuote(
            "C'est quelque chose de sérieux que la véritable joie.",
            "Sénèque",
            "Lettres à Lucilius, lettre XXIII — trad. Joseph Baillard, 1914"
        ),
        VerifiedQuote(
            "Si ce que nous appelons mal et tourment n'est ni mal ni tourment de soi, mais seulement que notre imagination lui donne cette qualité, il est en nous de la changer.",
            "Michel de Montaigne",
            "Essais, I, 14 — orthographe modernisée"
        ),
        VerifiedQuote(
            "La fortune fournit simplement la matière ; c'est à nous de lui donner la forme.",
            "Michel de Montaigne",
            "Essais, I, 14 — orthographe modernisée"
        ),
        VerifiedQuote(
            "Il y a de quoi bien et mal faire partout.",
            "Michel de Montaigne",
            "Essais, I, 39 — orthographe modernisée"
        ),
        VerifiedQuote(
            "Nous emportons nos fers avec nous.",
            "Michel de Montaigne",
            "Essais, I, 39 — orthographe modernisée"
        ),
        VerifiedQuote(
            "L'homme d'entendement n'a rien perdu, s'il a soi-même.",
            "Michel de Montaigne",
            "Essais, I, 39 — orthographe modernisée"
        ),
        VerifiedQuote(
            "Il se faut réserver une arrière-boutique toute nôtre, toute franche.",
            "Michel de Montaigne",
            "Essais, I, 39 — orthographe modernisée"
        ),
        VerifiedQuote(
            "Le monde n'est autre qu'un mouvement perpétuel.",
            "Michel de Montaigne",
            "Essais, III, 2 — édition Michaud, texte modernisé, 1907"
        ),
        VerifiedQuote(
            "Je ne le peins pas tel qu'il est, mais tel qu'il m'apparaît au passage.",
            "Michel de Montaigne",
            "Essais, III, 2 — édition Michaud, texte modernisé, 1907"
        ),
        VerifiedQuote(
            "Je suis allé dans les bois parce que je voulais vivre délibérément.",
            "Henry David Thoreau",
            "Walden, chapitre 2, Where I Lived, and What I Lived For — traduction libre"
        ),
        VerifiedQuote(
            "Je voulais vivre profondément et extraire toute la moelle de la vie.",
            "Henry David Thoreau",
            "Walden, chapitre 2 — traduction libre"
        ),
        VerifiedQuote(
            "Simplifiez, simplifiez.",
            "Henry David Thoreau",
            "Walden, chapitre 2 — traduction libre"
        ),
        VerifiedQuote(
            "Notre vie se disperse dans les détails.",
            "Henry David Thoreau",
            "Walden, chapitre 1, Economy — traduction libre"
        ),
        VerifiedQuote(
            "Être éveillé, c'est être vivant.",
            "Henry David Thoreau",
            "Walden, chapitre 2 — traduction libre"
        ),
        VerifiedQuote(
            "Le matin est le moment de l'éveil ; c'est l'heure où une aube se lève en moi.",
            "Henry David Thoreau",
            "Walden, chapitre 2 — traduction libre"
        ),
        VerifiedQuote(
            "Donner sa qualité à la journée, voilà le plus grand des arts.",
            "Henry David Thoreau",
            "Walden, chapitre 2 — traduction libre"
        ),
        VerifiedQuote(
            "Tout homme doit rendre sa vie digne d'être contemplée dans ses moments les plus élevés.",
            "Henry David Thoreau",
            "Walden, chapitre 2 — traduction libre"
        ),
        VerifiedQuote(
            "Aie confiance en toi-même : chaque cœur vibre à cette corde d'acier.",
            "Ralph Waldo Emerson",
            "Essays: First Series, « Self-Reliance » — traduction libre, 1841"
        ),
        VerifiedQuote(
            "Croire en sa propre pensée, voilà le génie.",
            "Ralph Waldo Emerson",
            "Essays: First Series, « Self-Reliance » — traduction libre, 1841"
        ),
        VerifiedQuote(
            "Rien n'est finalement sacré, sinon l'intégrité de ton propre esprit.",
            "Ralph Waldo Emerson",
            "Essays: First Series, « Self-Reliance » — traduction libre, 1841"
        ),
        VerifiedQuote(
            "Celui qui veut être un homme doit être non-conformiste.",
            "Ralph Waldo Emerson",
            "Essays: First Series, « Self-Reliance » — traduction libre, 1841"
        ),
        VerifiedQuote(
            "Une cohérence aveugle est l’épouvantail des petits esprits.",
            "Ralph Waldo Emerson",
            "Essays: First Series, « Self-Reliance » — traduction libre, 1841"
        ),
        VerifiedQuote(
            "Rien ne peut t'apporter la paix, sinon toi-même.",
            "Ralph Waldo Emerson",
            "Essays: First Series, « Self-Reliance » — traduction libre, 1841"
        ),
        VerifiedQuote(
            "Dis aujourd'hui ce que tu penses aujourd'hui, et demain ce que tu penseras demain.",
            "Ralph Waldo Emerson",
            "Essays: First Series, « Self-Reliance » — traduction libre, 1841"
        ),
        VerifiedQuote(
            "Les voix que nous entendons dans la solitude s'affaiblissent lorsque nous entrons dans le monde.",
            "Ralph Waldo Emerson",
            "Essays: First Series, « Self-Reliance » — traduction libre, 1841"
        ),
        VerifiedQuote(
            "On a souvent besoin d'un plus petit que soi.",
            "Jean de La Fontaine",
            "Fables, livre II, fable 11, « Le Lion et le Rat »"
        ),
        VerifiedQuote(
            "Patience et longueur de temps font plus que force ni que rage.",
            "Jean de La Fontaine",
            "Fables, livre II, fable 11, « Le Lion et le Rat »"
        ),
        VerifiedQuote(
            "Rien ne sert de courir ; il faut partir à point.",
            "Jean de La Fontaine",
            "Fables, livre VI, fable 10, « Le Lièvre et la Tortue »"
        ),
        VerifiedQuote(
            "Elle se hâte avec lenteur.",
            "Jean de La Fontaine",
            "Fables, livre VI, fable 10, « Le Lièvre et la Tortue »"
        ),
        VerifiedQuote(
            "Travaillez, prenez de la peine : c'est le fonds qui manque le moins.",
            "Jean de La Fontaine",
            "Fables, livre V, fable 9, « Le Laboureur et ses enfants »"
        ),
        VerifiedQuote(
            "Le travail est un trésor.",
            "Jean de La Fontaine",
            "Fables, livre V, fable 9, « Le Laboureur et ses enfants »"
        ),
        VerifiedQuote(
            "Aide-toi, le ciel t'aidera.",
            "Jean de La Fontaine",
            "Fables, livre VI, fable 18, « Le Charretier embourbé »"
        ),
        VerifiedQuote(
            "Hercule veut qu'on se remue ; puis il aide les gens.",
            "Jean de La Fontaine",
            "Fables, livre VI, fable 18, « Le Charretier embourbé »"
        ),
        VerifiedQuote(
            "Je plie et ne romps pas.",
            "Jean de La Fontaine",
            "Fables, livre I, fable 22, « Le Chêne et le Roseau »"
        ),
        VerifiedQuote(
            "Les vents me sont moins qu'à vous redoutables.",
            "Jean de La Fontaine",
            "Fables, livre I, fable 22, « Le Chêne et le Roseau »"
        ),
        VerifiedQuote(
            "Il se faut entr'aider ; c'est la loi de nature.",
            "Jean de La Fontaine",
            "Fables, livre VIII, fable 17, « L'Âne et le Chien »"
        ),
        VerifiedQuote(
            "Je conclus qu'il faut qu'on s'entraide.",
            "Jean de La Fontaine",
            "Fables, livre VIII, fable 17, « L'Âne et le Chien »"
        ),
        VerifiedQuote(
            "J'irai par la forêt, j'irai par la montagne.",
            "Victor Hugo",
            "Les Contemplations, IV, XIV, « Demain, dès l'aube… », 1847"
        ),
        VerifiedQuote(
            "Je marcherai les yeux fixés sur mes pensées.",
            "Victor Hugo",
            "Les Contemplations, IV, XIV, « Demain, dès l'aube… », 1847"
        ),
        VerifiedQuote(
            "Seul, le silence est grand ; tout le reste est faiblesse.",
            "Alfred de Vigny",
            "Les Destinées, « La Mort du loup », 1843"
        ),
        VerifiedQuote(
            "Fais énergiquement ta longue et lourde tâche.",
            "Alfred de Vigny",
            "Les Destinées, « La Mort du loup », 1843"
        ),
        VerifiedQuote(
            "Dans la voie où le sort a voulu t'appeler.",
            "Alfred de Vigny",
            "Les Destinées, « La Mort du loup », 1843"
        ),
        VerifiedQuote(
            "Jusqu'à ce haut degré de stoïque fierté.",
            "Alfred de Vigny",
            "Les Destinées, « La Mort du loup », 1843"
        ),
        VerifiedQuote(
            "L'homme n'est qu'un roseau, le plus faible de la nature ; mais c'est un roseau pensant.",
            "Blaise Pascal",
            "Pensées, fragment Brunschvicg 347"
        ),
        VerifiedQuote(
            "Toute notre dignité consiste donc en la pensée.",
            "Blaise Pascal",
            "Pensées, fragment Brunschvicg 347"
        ),
        VerifiedQuote(
            "Au-dessus des étangs, au-dessus des vallées, des montagnes, des bois, des nuages, des mers.",
            "Charles Baudelaire",
            "Les Fleurs du mal, « Élévation »"
        ),
        VerifiedQuote(
            "Va te purifier dans l'air supérieur.",
            "Charles Baudelaire",
            "Les Fleurs du mal, « Élévation »"
        ),
        VerifiedQuote(
            "Heureux celui qui peut d'une aile vigoureuse s'élancer vers les champs lumineux et sereins.",
            "Charles Baudelaire",
            "Les Fleurs du mal, « Élévation »"
        ),
        VerifiedQuote(
            "Il semble qu'en s'élevant au-dessus du séjour des hommes on y laisse tous les sentiments bas et terrestres.",
            "Jean-Jacques Rousseau",
            "Julie ou la Nouvelle Héloïse, I, 23"
        ),
        VerifiedQuote(
            "Souvent sur la montagne, à l'ombre du vieux chêne, au coucher du soleil, tristement je m'assieds.",
            "Alphonse de Lamartine",
            "Méditations poétiques, « L'Isolement »"
        ),
        VerifiedQuote(
            "Et je dis : « Nulle part le bonheur ne m'attend. »",
            "Alphonse de Lamartine",
            "Méditations poétiques, « L'Isolement »"
        ),
        VerifiedQuote(
            "Que ne puis-je, porté sur le char de l'Aurore, vague objet de mes vœux, m'élancer jusqu'à toi !",
            "Alphonse de Lamartine",
            "Méditations poétiques, « L'Isolement »"
        ),
        VerifiedQuote(
            "Derrière les ennuis et les vastes chagrins qui chargent de leur poids l'existence brumeuse.",
            "Charles Baudelaire",
            "Les Fleurs du mal, « Élévation »"
        ),
        VerifiedQuote(
            "On ne s'élève point aux grandes vérités sans enthousiasme.",
            "Vauvenargues",
            "Réflexions et maximes, 335"
        ),
        VerifiedQuote(
            "Les grands hommes parlent comme la nature, simplement.",
            "Vauvenargues",
            "Réflexions et maximes, 421"
        ),
        VerifiedQuote(
            "Hâtez-vous lentement, et, sans perdre courage, vingt fois sur le métier remettez votre ouvrage.",
            "Nicolas Boileau",
            "L'Art poétique, chant I"
        ),
        VerifiedQuote(
            "Polissez-le sans cesse et le repolissez.",
            "Nicolas Boileau",
            "L'Art poétique, chant I"
        ),
        VerifiedQuote(
            "Nous avons plus de force que de volonté.",
            "La Rochefoucauld",
            "Maximes, 30"
        ),
        VerifiedQuote(
            "En toute chose il faut considérer la fin.",
            "Jean de La Fontaine",
            "Fables, III, 5"
        ),
        VerifiedQuote(
            "Il faut cultiver notre jardin.",
            "Voltaire",
            "Candide, chap. 30"
        ),
        VerifiedQuote(
            "Il y a peu de situations désespérées pour un esprit ferme.",
            "Vauvenargues",
            "Réflexions et maximes, 456"
        ),
        VerifiedQuote(
            "Le désespoir est plus trompeur que l'espérance.",
            "Vauvenargues",
            "Réflexions et maximes, 455"
        ),
        VerifiedQuote(
            "Plus nous agissons, plus nous produisons, plus nous vivons.",
            "Vauvenargues",
            "Réflexions et maximes, 594"
        ),
        VerifiedQuote(
            "Rien de grand ne comporte la médiocrité.",
            "Vauvenargues",
            "Réflexions et maximes, 512"
        ),
        VerifiedQuote(
            "Nous ne renonçons pas aux biens que nous nous sentons capables d'acquérir.",
            "Vauvenargues",
            "Réflexions et maximes, 514"
        ),
        VerifiedQuote(
            "La Nature est un temple où de vivants piliers laissent parfois sortir de confuses paroles.",
            "Charles Baudelaire",
            "Les Fleurs du mal, « Correspondances »"
        ),
        VerifiedQuote(
            "Les parfums, les couleurs et les sons se répondent.",
            "Charles Baudelaire",
            "Les Fleurs du mal, « Correspondances »"
        ),
        VerifiedQuote(
            "Mais la nature est là qui t'invite et qui t'aime.",
            "Alphonse de Lamartine",
            "Méditations poétiques, « Le Vallon »"
        ),
        VerifiedQuote(
            "Plonge-toi dans son sein qu'elle t'ouvre toujours.",
            "Alphonse de Lamartine",
            "Méditations poétiques, « Le Vallon »"
        ),
        VerifiedQuote(
            "Salut ! bois couronnés d'un reste de verdure !",
            "Alphonse de Lamartine",
            "Méditations poétiques, « L'Automne »"
        ),
        VerifiedQuote(
            "Par les soirs bleus d'été, j'irai dans les sentiers.",
            "Arthur Rimbaud",
            "Poésies, « Sensation »"
        ),
        VerifiedQuote(
            "Je ne parlerai pas, je ne penserai rien.",
            "Arthur Rimbaud",
            "Poésies, « Sensation »"
        ),
        VerifiedQuote(
            "Le silence éternel de ces espaces infinis m'effraie.",
            "Blaise Pascal",
            "Pensées, Brunschvicg 206"
        ),
        VerifiedQuote(
            "Il n'est rien dans la nature qui ne soit une image de la vie humaine.",
            "Vauvenargues",
            "Réflexions et maximes, 624"
        ),
        VerifiedQuote(
            "La nature se joue de nos petites règles.",
            "Vauvenargues",
            "Réflexions et maximes, 361"
        ),
        VerifiedQuote(
            "Heureux qui, comme Ulysse, a fait un beau voyage.",
            "Joachim du Bellay",
            "Les Regrets, sonnet 31"
        ),
        VerifiedQuote(
            "Homme libre, toujours tu chériras la mer !",
            "Charles Baudelaire",
            "Les Fleurs du mal, « L'Homme et la mer »"
        ),
        VerifiedQuote(
            "Mais les vrais voyageurs sont ceux-là seuls qui partent pour partir.",
            "Charles Baudelaire",
            "Les Fleurs du mal, « Le Voyage »"
        ),
        VerifiedQuote(
            "Au fond de l'Inconnu pour trouver du nouveau !",
            "Charles Baudelaire",
            "Les Fleurs du mal, « Le Voyage »"
        ),
        VerifiedQuote(
            "Pour l'enfant, amoureux de cartes et d'estampes, l'univers est égal à son vaste appétit.",
            "Charles Baudelaire",
            "Les Fleurs du mal, « Le Voyage »"
        ),
        VerifiedQuote(
            "Et j'irai loin, bien loin, comme un bohémien.",
            "Arthur Rimbaud",
            "Poésies, « Sensation »"
        ),
        VerifiedQuote(
            "Je m'en allais, les poings dans mes poches crevées.",
            "Arthur Rimbaud",
            "Poésies, « Ma Bohème »"
        ),
        VerifiedQuote(
            "Comme je descendais des Fleuves impassibles, je ne me sentis plus guidé par les haleurs.",
            "Arthur Rimbaud",
            "« Le Bateau ivre »"
        ),
        VerifiedQuote(
            "La marche a quelque chose qui anime et avive mes idées.",
            "Jean-Jacques Rousseau",
            "Les Confessions, livre IV"
        ),
        VerifiedQuote(
            "L'homme est né libre, et partout il est dans les fers.",
            "Jean-Jacques Rousseau",
            "Du contrat social, I, 1"
        ),
        VerifiedQuote(
            "À vaincre sans péril, on triomphe sans gloire.",
            "Pierre Corneille",
            "Le Cid, II, 2"
        ),
        VerifiedQuote(
            "La valeur n'attend point le nombre des années.",
            "Pierre Corneille",
            "Le Cid, II, 2"
        ),
        VerifiedQuote(
            "Et le combat cessa faute de combattants.",
            "Pierre Corneille",
            "Le Cid, IV, 3"
        ),
        VerifiedQuote(
            "La parfaite valeur est de faire sans témoins ce qu'on serait capable de faire devant tout le monde.",
            "La Rochefoucauld",
            "Maximes, 216"
        ),
        VerifiedQuote(
            "Le soleil ni la mort ne se peuvent regarder fixement.",
            "La Rochefoucauld",
            "Maximes, 26"
        ),
        VerifiedQuote(
            "Quiconque ose de grandes choses risque inévitablement sa réputation.",
            "Vauvenargues",
            "Réflexions et maximes, 558"
        ),
        VerifiedQuote(
            "Il n'appartient qu'au courage de régler la vie.",
            "Vauvenargues",
            "Réflexions et maximes, 432"
        ),
        VerifiedQuote(
            "Ce ne peut être un vice dans les hommes de sentir leur force.",
            "Vauvenargues",
            "Réflexions et maximes, 458"
        ),
        VerifiedQuote(
            "Il arrive souvent qu'on nous estime à proportion que nous nous estimons nous-mêmes.",
            "Vauvenargues",
            "Réflexions et maximes, 459"
        ),
        VerifiedQuote(
            "Nous pouvons parfaitement connaître notre imperfection, sans être humiliés par cette vue.",
            "Vauvenargues",
            "Réflexions et maximes, 463"
        ),
        VerifiedQuote(
            "Le cœur a ses raisons que la raison ne connaît point.",
            "Blaise Pascal",
            "Pensées, Brunschvicg 277"
        ),
        VerifiedQuote(
            "Quand on ne trouve pas son repos en soi-même, il est inutile de le chercher ailleurs.",
            "La Rochefoucauld",
            "Maximes supprimées"
        ),
        VerifiedQuote(
            "L'homme est un apprenti, la douleur est son maître.",
            "Alfred de Musset",
            "« La Nuit d'octobre »"
        ),
        VerifiedQuote(
            "La solitude est à l'esprit ce que la diète est au corps, mortelle lorsqu'elle est trop longue, quoique nécessaire.",
            "Vauvenargues",
            "Réflexions et maximes, 446"
        ),
        VerifiedQuote(
            "L'esprit ne tient pas lieu de savoir.",
            "Vauvenargues",
            "Réflexions et maximes, 474"
        ),
        VerifiedQuote(
            "Rien ne dure que la vérité.",
            "Vauvenargues",
            "Réflexions et maximes, 466"
        ),
        VerifiedQuote(
            "Il y a des hommes qui vivent heureux sans le savoir.",
            "Vauvenargues",
            "Réflexions et maximes, 482"
        ),
        VerifiedQuote(
            "Il faut savoir mettre à profit l'indulgence de nos amis et la sévérité de nos ennemis.",
            "Vauvenargues",
            "Réflexions et maximes, 549"
        ),
        VerifiedQuote(
            "Voulez-vous dire de grandes choses, accoutumez-vous d'abord à n'en jamais dire de fausses.",
            "Vauvenargues",
            "Réflexions et maximes, 342"
        ),
        VerifiedQuote(
            "Les simplicités nous délassent des grandes spéculations.",
            "Vauvenargues",
            "Réflexions et maximes, 504"
        ),
        VerifiedQuote(
            "Ô temps, suspends ton vol ! et vous, heures propices, suspendez votre cours !",
            "Alphonse de Lamartine",
            "Méditations poétiques, « Le Lac »"
        ),
        VerifiedQuote(
            "L'homme n'a point de port, le temps n'a point de rive ; il coule, et nous passons !",
            "Alphonse de Lamartine",
            "Méditations poétiques, « Le Lac »"
        ),
        VerifiedQuote(
            "Aimons donc, aimons donc ! de l'heure fugitive, hâtons-nous, jouissons !",
            "Alphonse de Lamartine",
            "Méditations poétiques, « Le Lac »"
        ),
        VerifiedQuote(
            "Cueillez dès aujourd'hui les roses de la vie.",
            "Pierre de Ronsard",
            "Sonnets pour Hélène"
        ),
        VerifiedQuote(
            "Sous le pont Mirabeau coule la Seine.",
            "Guillaume Apollinaire",
            "Alcools, « Le Pont Mirabeau »"
        ),
        VerifiedQuote(
            "Vienne la nuit sonne l'heure, les jours s'en vont je demeure.",
            "Guillaume Apollinaire",
            "Alcools, « Le Pont Mirabeau »"
        ),
        VerifiedQuote(
            "Mais où sont les neiges d'antan ?",
            "François Villon",
            "« Ballade des dames du temps jadis »"
        ),
        VerifiedQuote(
            "Nous n'avons pas assez de temps pour réfléchir toutes nos actions.",
            "Vauvenargues",
            "Réflexions et maximes, 493"
        ),
        VerifiedQuote(
            "Rien de long n'est fort agréable, pas même la vie ; cependant on l'aime.",
            "Vauvenargues",
            "Réflexions et maximes, 698"
        ),
        VerifiedQuote(
            "L'espérance est le seul bien que le dégoût respecte.",
            "Vauvenargues",
            "Réflexions et maximes, 690"
        ),
        VerifiedQuote(
            "Quiconque a beaucoup vu peut avoir beaucoup retenu.",
            "Jean de La Fontaine",
            "Fables, I, 8"
        ),
        VerifiedQuote(
            "Que sais-je ?",
            "Michel de Montaigne",
            "Essais, II, 12"
        ),
        VerifiedQuote(
            "C'est une absolue perfection, et comme divine, de savoir jouir loyalement de son être.",
            "Michel de Montaigne",
            "Essais, III, 13"
        ),
        VerifiedQuote(
            "C'est moi que je peins.",
            "Michel de Montaigne",
            "Essais, « Au lecteur »"
        ),
        VerifiedQuote(
            "On va dans la fortune et dans la vertu le plus loin qu'on peut.",
            "Vauvenargues",
            "Réflexions et maximes, 454"
        ),
        VerifiedQuote(
            "Il faut être né raisonnable ; car on tire peu de fruit des lumières et de l'expérience d'autrui.",
            "Vauvenargues",
            "Réflexions et maximes, 601"
        ),
        VerifiedQuote(
            "Les passions des hommes sont autant de chemins ouverts pour aller jusqu'à eux.",
            "Vauvenargues",
            "Réflexions et maximes, 483"
        ),
        VerifiedQuote(
            "La lumière est le premier fruit de la naissance, pour nous enseigner que la vérité est le plus grand bien de la vie.",
            "Vauvenargues",
            "Réflexions et maximes, 465"
        ),
        VerifiedQuote(
            "La nécessité nous délivre de l'embarras du choix.",
            "Vauvenargues",
            "Réflexions et maximes, 592"
        ),
        VerifiedQuote(
            "Les grands hommes le sont quelquefois jusque dans les petites choses.",
            "Vauvenargues",
            "Réflexions et maximes, 552"
        )
    )

    init {
        require(quotes.size == 160) {
            "Erreur : Altitude doit contenir exactement 160 citations."
        }
    }

    // Retourne une citation aléatoire.
    fun getRandomQuote(): VerifiedQuote {
        return quotes.random()
    }

    // Retourne une citation déterminée par la date (Citation du jour stable)
    fun getQuoteOfTheDay(dateIso: String? = null): VerifiedQuote {
        val targetDate = dateIso ?: java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        val dayHash = kotlin.math.abs(targetDate.hashCode())
        val index = dayHash % quotes.size
        return quotes[index]
    }

    // Retourne le nombre total de citations.
    fun getQuotesCount(): Int {
        return quotes.size
    }
}
