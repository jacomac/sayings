-- Traditional sayings, not translations invented to fill a parallel list.
-- Wording varies regionally. English translations below are literal glosses;
-- shared meanings are editorial equivalences, not claims of shared origins.
-- Temporary tables keep the curated mapping out of the permanent schema.
CREATE TEMP TABLE proverb_meanings (
    theme text PRIMARY KEY,
    meaning text NOT NULL
) ON COMMIT DROP;

INSERT INTO proverb_meanings VALUES
    ('appearances', 'Appearances can be misleading; outward attractiveness is not proof of real value.'),
    ('actions', 'Actions or results matter more than words or promises.'),
    ('unity', 'Working together makes people stronger than acting alone.'),
    ('prudence', 'Consider the consequences carefully before taking an irreversible action.'),
    ('effort', 'Rewards require work; worthwhile results do not come without effort.'),
    ('adversity', 'A misfortune can bring an unexpected benefit or be followed by better circumstances.'),
    ('reciprocity', 'People tend to experience consequences corresponding to their own actions.'),
    ('opportunity', 'Act while an opportunity is available rather than letting the right moment pass.'),
    ('persistence', 'Small repeated efforts accumulate and eventually achieve a significant result.'),
    ('home', 'One feels most comfortable in one''s own home.'),
    ('certainty', 'A small certain gain is preferable to a larger but uncertain possibility.'),
    ('haste', 'Excessive haste leads to mistakes or poor results.'),
    ('late', 'Doing something late is better than not doing it at all.'),
    ('friends', 'True friends are revealed by their willingness to help during difficult times.'),
    ('experience', 'A painful experience makes a person cautious about similar situations.'),
    ('silence', 'Keeping silent can be wiser or more valuable than speaking.'),
    ('patience', 'Good results take time; a substantial task cannot be completed immediately.'),
    ('prevention', 'Preventing a problem is better than having to remedy it afterwards.'),
    ('beginnings', 'A good start provides a substantial advantage in completing a task.'),
    ('asking', 'Asking for guidance helps one find the way or achieve a goal.'),
    ('need', 'Necessity encourages people to find solutions and develop new skills.'),
    ('health', 'Health is more valuable than material wealth.');

CREATE TEMP TABLE eu_proverb_seed (
    language text NOT NULL,
    theme text NOT NULL REFERENCES proverb_meanings(theme),
    original_text text NOT NULL,
    translated_text text NOT NULL,
    PRIMARY KEY (language, original_text)
) ON COMMIT DROP;

INSERT INTO eu_proverb_seed VALUES
    -- English
    ('English', 'appearances', 'Do not judge a book by its cover.', 'Do not judge a book by its cover.'),
    ('English', 'health', 'Health is better than wealth.', 'Health is better than wealth.'),
    ('English', 'unity', 'Many hands make light work.', 'Many hands make light work.'),
    ('English', 'prudence', 'Look before you leap.', 'Look before you leap.'),
    ('English', 'effort', 'No pain, no gain.', 'No pain, no gain.'),
    ('English', 'adversity', 'Every cloud has a silver lining.', 'Every cloud has a silver lining.'),
    ('English', 'reciprocity', 'As you sow, so shall you reap.', 'As you sow, so shall you reap.'),
    ('English', 'opportunity', 'Make hay while the sun shines.', 'Make hay while the sun shines.'),
    ('English', 'persistence', 'Little strokes fell great oaks.', 'Little strokes fell great oaks.'),
    ('English', 'home', 'There is no place like home.', 'There is no place like home.'),
    -- German
    ('German', 'appearances', 'Es ist nicht alles Gold, was glänzt.', 'Not everything that shines is gold.'),
    ('German', 'actions', 'Taten sagen mehr als Worte.', 'Deeds say more than words.'),
    ('German', 'unity', 'Viele Hände machen der Arbeit schnell ein Ende.', 'Many hands bring the work to a quick end.'),
    ('German', 'prudence', 'Erst denken, dann handeln.', 'Think first, then act.'),
    ('German', 'effort', 'Ohne Fleiß kein Preis.', 'Without diligence, no prize.'),
    ('German', 'adversity', 'Wo sich eine Tür schließt, öffnet sich eine andere.', 'Where one door closes, another opens.'),
    ('German', 'reciprocity', 'Wie man in den Wald hineinruft, so schallt es heraus.', 'As you call into the forest, so it echoes back.'),
    ('German', 'opportunity', 'Man muss das Eisen schmieden, solange es heiß ist.', 'One must forge the iron while it is hot.'),
    ('German', 'persistence', 'Steter Tropfen höhlt den Stein.', 'A constant drop hollows the stone.'),
    ('German', 'home', 'Trautes Heim, Glück allein.', 'Dear home, happiness alone.'),
    -- French
    ('French', 'appearances', 'L''habit ne fait pas le moine.', 'The habit does not make the monk.'),
    ('French', 'actions', 'C''est au pied du mur qu''on voit le maçon.', 'It is at the foot of the wall that one sees the mason.'),
    ('French', 'unity', 'L''union fait la force.', 'Unity makes strength.'),
    ('French', 'prudence', 'Il faut tourner sa langue sept fois dans sa bouche avant de parler.', 'One must turn one''s tongue seven times in one''s mouth before speaking.'),
    ('French', 'effort', 'On n''a rien sans rien.', 'One gets nothing for nothing.'),
    ('French', 'adversity', 'À quelque chose malheur est bon.', 'Misfortune is good for something.'),
    ('French', 'reciprocity', 'Qui sème le vent récolte la tempête.', 'Who sows the wind reaps the storm.'),
    ('French', 'opportunity', 'Il faut battre le fer pendant qu''il est chaud.', 'One must strike the iron while it is hot.'),
    ('French', 'persistence', 'Petit à petit, l''oiseau fait son nid.', 'Little by little, the bird builds its nest.'),
    ('French', 'home', 'On n''est jamais si bien que chez soi.', 'One is never as well as at home.'),
    -- Italian
    ('Italian', 'appearances', 'L''abito non fa il monaco.', 'The habit does not make the monk.'),
    ('Italian', 'actions', 'Tra il dire e il fare c''è di mezzo il mare.', 'Between saying and doing lies the sea.'),
    ('Italian', 'unity', 'L''unione fa la forza.', 'Unity makes strength.'),
    ('Italian', 'prudence', 'Prima pensa, poi parla.', 'First think, then speak.'),
    ('Italian', 'effort', 'Chi non semina non raccoglie.', 'Who does not sow does not harvest.'),
    ('Italian', 'adversity', 'Non tutti i mali vengono per nuocere.', 'Not all evils come to cause harm.'),
    ('Italian', 'reciprocity', 'Chi semina vento raccoglie tempesta.', 'Who sows wind harvests a storm.'),
    ('Italian', 'opportunity', 'Batti il ferro finché è caldo.', 'Strike the iron while it is hot.'),
    ('Italian', 'persistence', 'La goccia scava la pietra.', 'The drop hollows the stone.'),
    ('Italian', 'home', 'Casa mia, casa mia, per piccina che tu sia, tu mi sembri una badia.', 'My home, my home, small as you may be, you seem an abbey to me.'),
    -- Greek
    ('Greek', 'appearances', 'Ό,τι λάμπει δεν είναι χρυσός.', 'Whatever shines is not gold.'),
    ('Greek', 'prudence', 'Δέκα φορές μέτρα και μία κόψε.', 'Measure ten times and cut once.'),
    ('Greek', 'effort', 'Αγαθά κόποις κτώνται.', 'Good things are acquired through toil.'),
    ('Greek', 'adversity', 'Ουδέν κακόν αμιγές καλού.', 'No evil is unmixed with good.'),
    ('Greek', 'reciprocity', 'Όπως έστρωσες, θα κοιμηθείς.', 'As you made your bed, so you will sleep.'),
    ('Greek', 'patience', 'Αγάλι αγάλι γίνεται η αγουρίδα μέλι.', 'Slowly, slowly, the unripe grape becomes honey.'),
    ('Greek', 'certainty', 'Κάλλιο πέντε και στο χέρι παρά δέκα και καρτέρει.', 'Better five in the hand than ten and waiting.'),
    ('Greek', 'late', 'Κάλλιο αργά παρά ποτέ.', 'Better late than never.'),
    ('Greek', 'friends', 'Ο φίλος στην ανάγκη φαίνεται.', 'A friend shows himself in need.'),
    ('Greek', 'asking', 'Ρωτώντας πας στην Πόλη.', 'By asking, you reach the City.'),
    -- Spanish
    ('Spanish', 'appearances', 'No es oro todo lo que reluce.', 'Not everything that glitters is gold.'),
    ('Spanish', 'actions', 'Obras son amores y no buenas razones.', 'Deeds are love, not fine reasons.'),
    ('Spanish', 'unity', 'La unión hace la fuerza.', 'Unity makes strength.'),
    ('Spanish', 'prevention', 'Más vale prevenir que curar.', 'Better to prevent than to cure.'),
    ('Spanish', 'effort', 'El que algo quiere, algo le cuesta.', 'Whoever wants something pays a price for it.'),
    ('Spanish', 'adversity', 'No hay mal que por bien no venga.', 'There is no evil that does not come for some good.'),
    ('Spanish', 'reciprocity', 'Quien siembra vientos recoge tempestades.', 'Who sows winds harvests storms.'),
    ('Spanish', 'persistence', 'Poco a poco se anda lejos.', 'Little by little one travels far.'),
    ('Spanish', 'certainty', 'Más vale pájaro en mano que ciento volando.', 'Better a bird in the hand than a hundred flying.'),
    ('Spanish', 'home', 'Como en casa, en ningún sitio.', 'There is no place like home.'),
    -- Irish
    ('Irish', 'appearances', 'Ní hé an duine is áille is fearr.', 'The most beautiful person is not the best.'),
    ('Irish', 'unity', 'Ní neart go cur le chéile.', 'There is no strength without coming together.'),
    ('Irish', 'effort', 'Ní bhfaightear iasc gan dua.', 'Fish are not obtained without effort.'),
    ('Irish', 'beginnings', 'Tús maith leath na hoibre.', 'A good start is half the work.'),
    ('Irish', 'opportunity', 'Buail an iarann agus é te.', 'Strike the iron while it is hot.'),
    ('Irish', 'persistence', 'I ndiaidh a chéile a thógtar na caisleáin.', 'The castles are built one after another.'),
    ('Irish', 'home', 'Níl aon tinteán mar do thinteán féin.', 'There is no hearth like your own hearth.'),
    ('Irish', 'silence', 'Is binn béal ina thost.', 'A silent mouth is sweet.'),
    ('Irish', 'need', 'Múineann gá seift.', 'Necessity teaches a device.'),
    ('Irish', 'health', 'Is fearr an tsláinte ná na táinte.', 'Health is better than herds of cattle.'),
    -- Portuguese
    ('Portuguese', 'appearances', 'Nem tudo o que luz é ouro.', 'Not everything that shines is gold.'),
    ('Portuguese', 'actions', 'Mais vale fazer que dizer.', 'Doing is worth more than saying.'),
    ('Portuguese', 'unity', 'A união faz a força.', 'Unity makes strength.'),
    ('Portuguese', 'prevention', 'Mais vale prevenir do que remediar.', 'Better to prevent than to remedy.'),
    ('Portuguese', 'effort', 'Quem não trabalha não come.', 'Who does not work does not eat.'),
    ('Portuguese', 'adversity', 'Há males que vêm por bem.', 'There are evils that come for good.'),
    ('Portuguese', 'reciprocity', 'Quem semeia ventos colhe tempestades.', 'Who sows winds harvests storms.'),
    ('Portuguese', 'opportunity', 'Malha o ferro enquanto está quente.', 'Hammer the iron while it is hot.'),
    ('Portuguese', 'persistence', 'Grão a grão, enche a galinha o papo.', 'Grain by grain, the hen fills her crop.'),
    ('Portuguese', 'certainty', 'Mais vale um pássaro na mão do que dois a voar.', 'Better a bird in the hand than two flying.'),
    -- Danish
    ('Danish', 'appearances', 'Det er ikke alt guld, der glimrer.', 'Not everything that glitters is gold.'),
    ('Danish', 'actions', 'Handling siger mere end ord.', 'Action says more than words.'),
    ('Danish', 'persistence', 'Mange bække små gør en stor å.', 'Many small streams make a large river.'),
    ('Danish', 'effort', 'Man må yde, før man kan nyde.', 'One must give before one can enjoy.'),
    ('Danish', 'reciprocity', 'Som man reder, så ligger man.', 'As one makes the bed, so one lies.'),
    ('Danish', 'opportunity', 'Man skal smede, mens jernet er varmt.', 'One must forge while the iron is hot.'),
    ('Danish', 'home', 'Ude godt, hjemme bedst.', 'Away is good, home is best.'),
    ('Danish', 'certainty', 'En fugl i hånden er bedre end ti på taget.', 'A bird in the hand is better than ten on the roof.'),
    ('Danish', 'haste', 'Hastværk er lastværk.', 'Hasty work is faulty work.'),
    ('Danish', 'experience', 'Brændt barn skyr ilden.', 'A burnt child shuns the fire.'),
    -- Swedish
    ('Swedish', 'appearances', 'Allt är inte guld som glimmar.', 'Not everything that glitters is gold.'),
    ('Swedish', 'unity', 'Enighet ger styrka.', 'Unity gives strength.'),
    ('Swedish', 'effort', 'Den som inte arbetar ska inte heller äta.', 'Whoever does not work should not eat either.'),
    ('Swedish', 'reciprocity', 'Som man bäddar får man ligga.', 'As one makes the bed, so one must lie.'),
    ('Swedish', 'opportunity', 'Man ska smida medan järnet är varmt.', 'One should forge while the iron is hot.'),
    ('Swedish', 'persistence', 'Många bäckar små gör en stor å.', 'Many small streams make a large river.'),
    ('Swedish', 'home', 'Borta bra men hemma bäst.', 'Away is good but home is best.'),
    ('Swedish', 'certainty', 'Bättre en fågel i handen än tio i skogen.', 'Better a bird in the hand than ten in the forest.'),
    ('Swedish', 'experience', 'Bränt barn skyr elden.', 'A burnt child shuns the fire.'),
    ('Swedish', 'late', 'Bättre sent än aldrig.', 'Better late than never.'),
    -- Finnish
    ('Finnish', 'appearances', 'Ei kaikki ole kultaa, mikä kiiltää.', 'Not everything that shines is gold.'),
    ('Finnish', 'actions', 'Ei suuria sanoja, vaan pieniä tekoja.', 'Not great words, but small deeds.'),
    ('Finnish', 'prudence', 'Mittaa kahdesti, leikkaa kerran.', 'Measure twice, cut once.'),
    ('Finnish', 'effort', 'Ei leipä laiskalle kasva.', 'Bread does not grow for the lazy.'),
    ('Finnish', 'reciprocity', 'Niin metsä vastaa kuin sinne huudetaan.', 'The forest answers as one shouts into it.'),
    ('Finnish', 'opportunity', 'Tao silloin, kun rauta on kuumaa.', 'Forge when the iron is hot.'),
    ('Finnish', 'patience', 'Hiljaa hyvä tulee.', 'Good comes slowly.'),
    ('Finnish', 'home', 'Oma koti kullan kallis.', 'One''s own home is precious as gold.'),
    ('Finnish', 'certainty', 'Parempi pyy pivossa kuin kymmenen oksalla.', 'Better a hazel grouse in the hand than ten on a branch.'),
    ('Finnish', 'late', 'Parempi myöhään kuin ei milloinkaan.', 'Better late than never.'),
    -- Dutch
    ('Dutch', 'appearances', 'Het is niet al goud wat er blinkt.', 'Not everything that shines is gold.'),
    ('Dutch', 'actions', 'Geen woorden maar daden.', 'Not words but deeds.'),
    ('Dutch', 'prudence', 'Bezint eer ge begint.', 'Consider before you begin.'),
    ('Dutch', 'effort', 'Voor niets gaat de zon op.', 'Only the sun rises for nothing.'),
    ('Dutch', 'reciprocity', 'Wie wind zaait, zal storm oogsten.', 'Who sows wind will harvest a storm.'),
    ('Dutch', 'opportunity', 'Men moet het ijzer smeden als het heet is.', 'One must forge the iron when it is hot.'),
    ('Dutch', 'persistence', 'De aanhouder wint.', 'The persistent one wins.'),
    ('Dutch', 'home', 'Oost west, thuis best.', 'East or west, home is best.'),
    ('Dutch', 'certainty', 'Beter één vogel in de hand dan tien in de lucht.', 'Better one bird in the hand than ten in the air.'),
    ('Dutch', 'haste', 'Haastige spoed is zelden goed.', 'Hasty speed is seldom good.'),
    -- Bulgarian
    ('Bulgarian', 'appearances', 'Не всичко, което блести, е злато.', 'Not everything that shines is gold.'),
    ('Bulgarian', 'unity', 'Сговорна дружина планина повдига.', 'A united group lifts a mountain.'),
    ('Bulgarian', 'prudence', 'Три пъти мери, един път режи.', 'Measure three times, cut once.'),
    ('Bulgarian', 'effort', 'Без труд няма плод.', 'Without work there is no fruit.'),
    ('Bulgarian', 'reciprocity', 'Каквото посееш, това ще пожънеш.', 'What you sow is what you will reap.'),
    ('Bulgarian', 'opportunity', 'Кови желязото, докато е горещо.', 'Forge the iron while it is hot.'),
    ('Bulgarian', 'persistence', 'Капка по капка вир става.', 'Drop by drop a pool forms.'),
    ('Bulgarian', 'certainty', 'По-добре врабче в ръката, отколкото орел в небето.', 'Better a sparrow in the hand than an eagle in the sky.'),
    ('Bulgarian', 'haste', 'Бързата работа — срам за майстора.', 'Hasty work is a disgrace to the craftsman.'),
    ('Bulgarian', 'friends', 'Приятел в нужда се познава.', 'A friend is known in need.'),
    -- Croatian
    ('Croatian', 'appearances', 'Nije zlato sve što sja.', 'Not everything that shines is gold.'),
    ('Croatian', 'unity', 'Složna braća kuću grade.', 'Brothers in harmony build a house.'),
    ('Croatian', 'prudence', 'Ispeci pa reci.', 'Bake it, then say it.'),
    ('Croatian', 'effort', 'Bez muke nema nauke.', 'Without hardship there is no learning.'),
    ('Croatian', 'adversity', 'Svako zlo za neko dobro.', 'Every evil is for some good.'),
    ('Croatian', 'reciprocity', 'Kako siješ, tako ćeš i žeti.', 'As you sow, so you will reap.'),
    ('Croatian', 'opportunity', 'Željezo se kuje dok je vruće.', 'Iron is forged while it is hot.'),
    ('Croatian', 'home', 'Svuda je lijepo, ali doma je najljepše.', 'It is beautiful everywhere, but most beautiful at home.'),
    ('Croatian', 'certainty', 'Bolje vrabac u ruci nego golub na grani.', 'Better a sparrow in the hand than a pigeon on a branch.'),
    ('Croatian', 'late', 'Bolje ikad nego nikad.', 'Better ever than never.'),
    -- Czech
    ('Czech', 'appearances', 'Není všechno zlato, co se třpytí.', 'Not everything that glitters is gold.'),
    ('Czech', 'actions', 'Skutky mluví hlasitěji než slova.', 'Deeds speak louder than words.'),
    ('Czech', 'prudence', 'Dvakrát měř, jednou řež.', 'Measure twice, cut once.'),
    ('Czech', 'effort', 'Bez práce nejsou koláče.', 'Without work there are no cakes.'),
    ('Czech', 'adversity', 'Všechno zlé je k něčemu dobré.', 'Everything bad is good for something.'),
    ('Czech', 'reciprocity', 'Jak se do lesa volá, tak se z lesa ozývá.', 'As one calls into the forest, so it echoes from the forest.'),
    ('Czech', 'opportunity', 'Kuj železo, dokud je žhavé.', 'Forge the iron while it is glowing.'),
    ('Czech', 'home', 'Všude dobře, doma nejlépe.', 'Everywhere is good, home is best.'),
    ('Czech', 'certainty', 'Lepší vrabec v hrsti než holub na střeše.', 'Better a sparrow in the fist than a pigeon on the roof.'),
    ('Czech', 'haste', 'Práce kvapná málo platná.', 'Hasty work is of little use.'),
    -- Estonian
    ('Estonian', 'appearances', 'Kõik ei ole kuld, mis hiilgab.', 'Not everything that glitters is gold.'),
    ('Estonian', 'unity', 'Ühenduses peitub jõud.', 'Strength lies in unity.'),
    ('Estonian', 'prudence', 'Üheksa korda mõõda, üks kord lõika.', 'Measure nine times, cut once.'),
    ('Estonian', 'effort', 'Kes ei tööta, see ei söö.', 'Who does not work does not eat.'),
    ('Estonian', 'reciprocity', 'Kuidas külvad, nõnda lõikad.', 'As you sow, so you reap.'),
    ('Estonian', 'opportunity', 'Rauda tuleb taguda, kuni see on kuum.', 'Iron must be hammered while it is hot.'),
    ('Estonian', 'persistence', 'Tilk tilga peale teeb viimaks mere.', 'Drop upon drop finally makes a sea.'),
    ('Estonian', 'home', 'Oma tuba, oma luba.', 'One''s own room, one''s own permission.'),
    ('Estonian', 'certainty', 'Parem varblane peos kui tuvi katusel.', 'Better a sparrow in the palm than a pigeon on the roof.'),
    ('Estonian', 'haste', 'Tasa sõuad, kaugele jõuad.', 'Row gently and you will get far.'),
    -- Hungarian
    ('Hungarian', 'appearances', 'Nem mind arany, ami fénylik.', 'Not all that shines is gold.'),
    ('Hungarian', 'unity', 'Sok lúd disznót győz.', 'Many geese defeat a pig.'),
    ('Hungarian', 'prudence', 'Kétszer mérj, egyszer vágj.', 'Measure twice, cut once.'),
    ('Hungarian', 'need', 'A szükség nagy mester.', 'Necessity is a great master.'),
    ('Hungarian', 'adversity', 'Minden rosszban van valami jó.', 'There is something good in every bad thing.'),
    ('Hungarian', 'reciprocity', 'Ki mint vet, úgy arat.', 'As one sows, so one reaps.'),
    ('Hungarian', 'opportunity', 'Addig üsd a vasat, amíg meleg.', 'Strike the iron while it is warm.'),
    ('Hungarian', 'persistence', 'Sok kicsi sokra megy.', 'Many small things amount to much.'),
    ('Hungarian', 'home', 'Mindenütt jó, de legjobb otthon.', 'Everywhere is good, but home is best.'),
    ('Hungarian', 'certainty', 'Jobb ma egy veréb, mint holnap egy túzok.', 'Better a sparrow today than a bustard tomorrow.'),
    -- Latvian
    ('Latvian', 'appearances', 'Ne viss ir zelts, kas spīd.', 'Not everything that shines is gold.'),
    ('Latvian', 'unity', 'Viena pagale nedeg.', 'One log does not burn.'),
    ('Latvian', 'effort', 'Bez darba nav maizes.', 'Without work there is no bread.'),
    ('Latvian', 'reciprocity', 'Ko sēsi, to pļausi.', 'What you sow, you will reap.'),
    ('Latvian', 'opportunity', 'Kal dzelzi, kamēr karsta.', 'Forge the iron while it is hot.'),
    ('Latvian', 'persistence', 'Piliens pa pilienam arī akmeni izdob.', 'Drop by drop even a stone is hollowed.'),
    ('Latvian', 'certainty', 'Labāk zīle rokā nekā mednis kokā.', 'Better a tit in the hand than a capercaillie in the tree.'),
    ('Latvian', 'haste', 'Lēnāk brauksi, tālāk tiksi.', 'Travel more slowly and you will get farther.'),
    ('Latvian', 'friends', 'Draugu iepazīst nelaimē.', 'A friend is known in misfortune.'),
    ('Latvian', 'late', 'Labāk vēlu nekā nekad.', 'Better late than never.'),
    -- Lithuanian
    ('Lithuanian', 'appearances', 'Ne viskas auksas, kas auksu žiba.', 'Not everything is gold that shines like gold.'),
    ('Lithuanian', 'unity', 'Vienas lauke ne karys.', 'One person in the field is not a warrior.'),
    ('Lithuanian', 'effort', 'Be darbo nėra duonos.', 'Without work there is no bread.'),
    ('Lithuanian', 'reciprocity', 'Ką pasėsi, tą ir pjausi.', 'What you sow is what you will reap.'),
    ('Lithuanian', 'opportunity', 'Kalk geležį, kol karšta.', 'Forge the iron while it is hot.'),
    ('Lithuanian', 'persistence', 'Lašas po lašo ir akmenį pratašo.', 'Drop after drop wears through even a stone.'),
    ('Lithuanian', 'home', 'Visur gerai, bet namie geriausia.', 'Everywhere is good, but home is best.'),
    ('Lithuanian', 'certainty', 'Geriau žvirblis rankoje negu briedis girioje.', 'Better a sparrow in the hand than a moose in the forest.'),
    ('Lithuanian', 'haste', 'Skubos darbą velnias renka.', 'The devil gathers hasty work.'),
    ('Lithuanian', 'friends', 'Draugą nelaimėje pažinsi.', 'You will know a friend in misfortune.'),
    -- Maltese
    ('Maltese', 'appearances', 'Mhux kulma jleqq hu deheb.', 'Not everything that shines is gold.'),
    ('Maltese', 'effort', 'Bla tbatija ma tasal imkien.', 'Without hardship you get nowhere.'),
    ('Maltese', 'reciprocity', 'Kif tiżra'' taħsad.', 'As you sow, you reap.'),
    ('Maltese', 'persistence', 'Bil-qatra l-qatra timtela l-ġarra.', 'Drop by drop the jar fills.'),
    ('Maltese', 'certainty', 'Għasfur f''idek aħjar minn mija fl-ajru.', 'A bird in your hand is better than a hundred in the air.'),
    ('Maltese', 'friends', 'Il-ħabib fil-bżonn jintgħaraf.', 'A friend is recognised in need.'),
    ('Maltese', 'late', 'Aħjar tard milli qatt.', 'Better late than never.'),
    ('Maltese', 'silence', 'Il-kelma fidda u s-skiet deheb.', 'Speech is silver and silence is gold.'),
    ('Maltese', 'asking', 'Min jistaqsi ma jiżbaljax.', 'Who asks does not go wrong.'),
    ('Maltese', 'beginnings', 'Il-bidu nofs ix-xogħol.', 'The beginning is half the work.'),
    -- Polish
    ('Polish', 'appearances', 'Nie wszystko złoto, co się świeci.', 'Not everything that shines is gold.'),
    ('Polish', 'prudence', 'Dwa razy mierz, raz tnij.', 'Measure twice, cut once.'),
    ('Polish', 'effort', 'Bez pracy nie ma kołaczy.', 'Without work there are no cakes.'),
    ('Polish', 'adversity', 'Nie ma tego złego, co by na dobre nie wyszło.', 'There is no bad thing that would not turn out for good.'),
    ('Polish', 'reciprocity', 'Jak sobie pościelesz, tak się wyśpisz.', 'As you make your bed, so you will sleep.'),
    ('Polish', 'opportunity', 'Kuj żelazo, póki gorące.', 'Forge the iron while it is hot.'),
    ('Polish', 'home', 'Wszędzie dobrze, ale w domu najlepiej.', 'Everywhere is good, but at home is best.'),
    ('Polish', 'certainty', 'Lepszy wróbel w garści niż gołąb na dachu.', 'Better a sparrow in the fist than a pigeon on the roof.'),
    ('Polish', 'haste', 'Gdy się człowiek spieszy, to się diabeł cieszy.', 'When a person hurries, the devil rejoices.'),
    ('Polish', 'friends', 'Prawdziwych przyjaciół poznaje się w biedzie.', 'True friends are known in hardship.'),
    -- Romanian
    ('Romanian', 'appearances', 'Nu tot ce strălucește e aur.', 'Not everything that shines is gold.'),
    ('Romanian', 'unity', 'Unde-s doi, puterea crește.', 'Where there are two, strength grows.'),
    ('Romanian', 'prudence', 'Măsoară de două ori și taie o dată.', 'Measure twice and cut once.'),
    ('Romanian', 'effort', 'Cine nu muncește nu mănâncă.', 'Who does not work does not eat.'),
    ('Romanian', 'reciprocity', 'Cum îți așterni, așa dormi.', 'As you make your bed, so you sleep.'),
    ('Romanian', 'opportunity', 'Bate fierul cât e cald.', 'Strike the iron while it is hot.'),
    ('Romanian', 'persistence', 'Picătura găurește piatra.', 'The drop makes a hole in the stone.'),
    ('Romanian', 'home', 'Nicăieri nu-i ca acasă.', 'Nowhere is like home.'),
    ('Romanian', 'certainty', 'Nu da vrabia din mână pe cioara de pe gard.', 'Do not give the sparrow in your hand for the crow on the fence.'),
    ('Romanian', 'friends', 'Prietenul la nevoie se cunoaște.', 'A friend is known in need.'),
    -- Slovak
    ('Slovak', 'appearances', 'Nie je všetko zlato, čo sa blyští.', 'Not everything that glitters is gold.'),
    ('Slovak', 'prudence', 'Dva razy meraj a raz rež.', 'Measure twice and cut once.'),
    ('Slovak', 'effort', 'Bez práce nie sú koláče.', 'Without work there are no cakes.'),
    ('Slovak', 'adversity', 'Všetko zlé je na niečo dobré.', 'Everything bad is good for something.'),
    ('Slovak', 'reciprocity', 'Ako sa do hory volá, tak sa z hory ozýva.', 'As one calls into the forest, so it echoes from the forest.'),
    ('Slovak', 'opportunity', 'Kuj železo, kým je horúce.', 'Forge the iron while it is hot.'),
    ('Slovak', 'home', 'Všade dobre, doma najlepšie.', 'Everywhere is good, home is best.'),
    ('Slovak', 'certainty', 'Lepší vrabec v hrsti ako holub na streche.', 'Better a sparrow in the fist than a pigeon on the roof.'),
    ('Slovak', 'haste', 'Práca chvatná, málo platná.', 'Hasty work is of little use.'),
    ('Slovak', 'friends', 'V núdzi poznáš priateľa.', 'In need you recognise a friend.'),
    -- Slovenian
    ('Slovenian', 'appearances', 'Ni vse zlato, kar se sveti.', 'Not everything that shines is gold.'),
    ('Slovenian', 'unity', 'V slogi je moč.', 'In harmony there is strength.'),
    ('Slovenian', 'prudence', 'Dvakrat meri, enkrat reži.', 'Measure twice, cut once.'),
    ('Slovenian', 'effort', 'Brez dela ni jela.', 'Without work there is no food.'),
    ('Slovenian', 'reciprocity', 'Kakor si boš postlal, tako boš spal.', 'As you make your bed, so you will sleep.'),
    ('Slovenian', 'opportunity', 'Železo se kuje, dokler je vroče.', 'Iron is forged while it is hot.'),
    ('Slovenian', 'home', 'Ljubo doma, kdor ga ima.', 'Home is dear to whoever has one.'),
    ('Slovenian', 'certainty', 'Bolje vrabec v roki kot golob na strehi.', 'Better a sparrow in the hand than a pigeon on the roof.'),
    ('Slovenian', 'late', 'Bolje pozno kot nikoli.', 'Better late than never.'),
    ('Slovenian', 'friends', 'V nesreči spoznaš prijatelja.', 'In misfortune you recognise a friend.');

-- Reuse a matching contribution instead of overwriting it. No IDs are hardcoded:
-- this also works when user contributions already exist before V4 is applied.
INSERT INTO sayings (original_text, translated_text, language_type, comment)
SELECT p.original_text, p.translated_text, l.id, m.meaning
FROM eu_proverb_seed p
JOIN language_types l ON l.language = p.language
JOIN proverb_meanings m ON m.theme = p.theme
ORDER BY l.id, p.original_text
ON CONFLICT (lower(original_text)) DO NOTHING;

CREATE TEMP TABLE eu_proverb_ids ON COMMIT DROP AS
SELECT s.id, p.theme, l.id AS language_id
FROM eu_proverb_seed p
JOIN language_types l ON l.language = p.language
JOIN sayings s ON lower(s.original_text) = lower(p.original_text)
             AND s.language_type = l.id;

-- Fail explicitly rather than silently losing a proverb because another language
-- already owns the same original_text under the application's global unique index.
DO $$
BEGIN
    IF (SELECT count(*) FROM eu_proverb_ids) <> 240 THEN
        RAISE EXCEPTION 'Expected 240 EU proverb mappings; check language or original-text conflicts';
    END IF;
END
$$;

-- Link all curated counterparts with the same meaning, only across languages.
-- Canonical ID ordering preserves the existing undirected relationship invariant.
INSERT INTO cross_connections (id_1, id_2)
SELECT a.id, b.id
FROM eu_proverb_ids a
JOIN eu_proverb_ids b ON a.theme = b.theme AND a.language_id <> b.language_id AND a.id < b.id
ON CONFLICT DO NOTHING;
