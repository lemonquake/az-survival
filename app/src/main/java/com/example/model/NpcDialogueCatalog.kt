package com.example.model

object NpcDialogueCatalog {
    fun getDialogueList(
        npcName: String,
        hero: HeroType,
        themeName: String,
        stage: Int,
        isEligibleForAljayGift: Boolean
    ): List<String> {
        return when (npcName) {
            "Alex" -> {
                when (hero) {
                    HeroType.AZRIN -> listOf(
                        "Ah, Azrin, my beautiful granddaughter! Come give your old grandpappa a cuddle! How is nature's spectral bow treating you?",
                        "My old eyes are dim, but I can see your mother Airah's calm focus in your stance and your father Aljay's radiant, unyielding spirit.",
                        "I hear you have progressed all the way to the $themeName (Stage $stage). Wrap up warmly and keep those bat stalkers at a distance, sweetheart! Jacqueline and I couldn't be prouder."
                    )
                    HeroType.AZRAEL -> listOf(
                        "Azrael, my beloved dark-witch granddaughter! Yes! Come let grandpappa Alex see what spell circles you are spinning today!",
                        "You inherit your grandmother Jacqueline's fiery passion and your father Aljay's supreme magical talent. But promise me you won't singe the family cabin garden roof with those flame nova rings!",
                        "Even on the deep, perilous maps of the $themeName, remember that your grandfather's prayers are always with you. Stay sweet and carry on, my girl."
                    )
                    HeroType.EZEKIEL -> listOf(
                        "Young Ezekiel, my valiant grand-nephew! Look at those thick golden armor plates your father Randy forged! Absolutely spectacular!",
                        "Your mother Christine tells me you are mastering the divine boomerang crosses in the temple paths. That is how a true lineage warrior defends the realms.",
                        "Be the steadfast shield vanguard for your sweet cousins Azrin and Azrael out there in the $themeName. Keep our home safe, boy!"
                    )
                    HeroType.RAPHAEL -> listOf(
                        "Raphael, my brilliant grand-nephew, the radiant priest of the sun! Your divine rays bring unmatched warmth to these creaking joints.",
                        "Your father Randy tells me you've mastered the accelerated spell recast tempo. You bring such grace to the Aljay family heritage, much like your aunt Airah.",
                        "When descending into the treacherous depths of the $themeName, keep those sun rays burning over your brother Ezekiel's vanguard. Go with my blessing!"
                    )
                    else -> listOf(
                        "Ah, ${hero.displayName}, greetings! The lineage of Aljay shines brightly in your eyes.",
                        "Step carefully into the $themeName (Stage $stage). The monsters are fierce, but your resolve is stronger.",
                        "Grandmother Jacqueline and I are watching over you. Return safely, champion!"
                    )
                }
            }
            "Jacqueline" -> {
                when (hero) {
                    HeroType.AZRIN -> listOf(
                        "Hello my sweet darling Azrin! Oh, let your grandmother Jacqueline fix your green feather hood. You look so slender! Have you been eating well, child?",
                        "Your grandpappa Alex won't stop bragging about your high critical archery scores to the guild, but I just want my sweet granddaughter safe.",
                        "Take this warm bowl of celestial root soup through that Portal. And please keep an eye on your sister Azrael! She gets so excited with her fire waves that she forgets to heal."
                    )
                    HeroType.AZRAEL -> listOf(
                        "Azrael, my precious, beautiful girl! Come let your grandma straighten your purple wizard robes. They are covered in volcanic ash and dust from the $themeName rifts again!",
                        "You carry your mother Airah's raw magic potential, but do remember to pace yourself, sweetie. Power is an exquisite flame, but it must be controlled.",
                        "If your cousins Ezekiel or Raphael tease you, just let grandma know and I'll scold them with my broom! Now drink this tea and go show those void beasts who runs the realms!"
                    )
                    HeroType.EZEKIEL -> listOf(
                        "Ezekiel, my giant darling nephew! Heavens, that gold-plated mail is so heavy! How do you even move in there without getting tired? Your father Randy works you too hard!",
                        "Your mother Christine told me you've been skipping your botanical orchard greens again. You need strength to hold that massive cross shield, dear!",
                        "I stuffed extra-large helpings of roasted sweet potatoes in your travel sack. Stay close to your solar brother Raphael, and defend your cousins Azrin and Azrael!"
                    )
                    HeroType.RAPHAEL -> listOf(
                        "Raphael, my sweet, gentle sunshine! Your sun warden light is a magnificent beacon. But look at you, so thin! You need more sleep than those books allow!",
                        "Your father Randy is always hammering steel at the cold forge, but your healing rays are what truly sustain our lineage. We are incredibly proud of you.",
                        "Keep those solar blessings shining over your brother Ezekiel's head out there in the $themeName. He charges straight in without thinking!"
                    )
                    else -> listOf(
                        "Greetings, ${hero.displayName}! Come closer, you look like you need a warm celestial root soup before your journey.",
                        "Stay safe on the maps of the $themeName. Power must be wielded with caution.",
                        "If you need anything, remember your town family is here. Go show those void beasts who runs the realms!"
                    )
                }
            }
            "Aljay" -> {
                val giftMsg = if (isEligibleForAljayGift) {
                    "Seeing you brave the perilous $themeName (Stage $stage) deeply reminds me of myself back when I was a young, aspiring adventurer starting with just a copper blade and a dream. Here, take this heavy satchel of 300 Gold Seeds from my guild vault to reinforce your stats at the cold forge or synaptic altar! Carry my fire, champion!"
                } else {
                    "Optimise your weapons at my cousin Randy's forge or Eufemia's altar before you step into the portal. Spacetime in the $themeName is thinning."
                }

                when (hero) {
                    HeroType.AZRIN -> listOf(
                        "Greetings, Azrin, my eldest daughter! I watched your archery practice. Your precision with the spectral bow is simply breathtaking!",
                        "Your arrows pierce through dimensions. Your grandparents Alex and Jacqueline tell everyone that you are the future of the Thirty-Three realms.",
                        giftMsg
                    )
                    HeroType.AZRAEL -> listOf(
                        "Azrael, my gifted daughter. I feel the fiery magic swirling within your flame rings. Your spell expansion and speed are magnificent.",
                        "Maintain absolute focus in the rifts of the $themeName. The void can be trickier than standard stalkers, but you are a true Overlord daughter.",
                        giftMsg
                    )
                    HeroType.EZEKIEL -> listOf(
                        "Greetings, Ezekiel, my honorable nephew! Your father Randy spoke of your tireless defense drills. The Holy Cross return momentum is difficult to manage.",
                        "But you've mastered it. Stand as the impenetrable golden fortress for your cousins Azrael and Azrin in the deep wilderness.",
                        giftMsg
                    )
                    HeroType.RAPHAEL -> listOf(
                        "Raphael, my wise sun-warden nephew! Healing and damage in one radiant loop is the most complete warden path imaginable.",
                        "Your mother Christine keeps praising your Sun Ray Zap casting speed. Shine your divine grace across the darkness of the $themeName.",
                        giftMsg
                    )
                    else -> listOf(
                        "Greetings, ${hero.displayName}! Attune your skills at Eufemia's altar before you step into the portal.",
                        "Maintain absolute focus in the rifts of the $themeName. The Overlord's final seal is beginning to fracture.",
                        giftMsg
                    )
                }
            }
            "Airah" -> {
                when (hero) {
                    HeroType.AZRIN -> listOf(
                        "Welcome back, Azrin, my sweet daughter. As your mother, I feel the dimensional flux swirling around your spectral nature strings.",
                        "The Portal's chronogrid is slightly unstable today. Rely on your swift movement sandals, and avoid standing too long in green fields.",
                        "I am always watching your progress. Take care of your sister Azrael."
                    )
                    HeroType.AZRAEL -> listOf(
                        "My beautiful Azrael. You carry the star magic within your veins. The flame rings are magnificent, but do not let power blind your caution.",
                        "The voids of the $themeName have deep temporal lines that can trap careless wizards. Attune your casting tempo faithfully, sweetie.",
                        "Your grandfather Alex fell asleep next to the orchard entrance again. Go tickle him with a tiny spark if you need some fun!"
                    )
                    HeroType.EZEKIEL -> listOf(
                        "Ezekiel, my brave nephew! Your golden armor is humming with sacred energy. You've masterfully bound your father Randy's steel with holy force.",
                        "But remember, the ultimate shield is built on love and family unity. Look after your cousins Azrin and Azrael out there.",
                        "The rifts of the $themeName are cold and toxic, let your holy fire keep everyone warm."
                    )
                    HeroType.RAPHAEL -> listOf(
                        "Raphael, my beloved nephew. Your solar wardings are a beautiful sight. Christine and I are so blessed to have you sustaining our family.",
                        "Spacetime is warping in the $themeName coordinates. Use your Chrono sand clock haste upgrade to cast your sun rays even faster.",
                        "Let the light lead your party to victory."
                    )
                    else -> listOf(
                        "Welcome, ${hero.displayName}. I feel the dimensional flux swirling around your spirit.",
                        "Attune your casting tempo faithfully, and rely on your swift movements in the rifts of the $themeName.",
                        "We are all watching your progress. Return to us victorious."
                    )
                }
            }
            "Christine" -> {
                when (hero) {
                    HeroType.EZEKIEL -> listOf(
                        "Ezekiel, my brave son! Come here, let your mother check your forehead... No fever? Thank goodness! You train far too hard in that forge with your father Randy.",
                        "Remember that life regeneration and armor are just as crucial as mighty strikes! Don't charge into the rifts of $themeName without checking your HP bar!",
                        "Your aunt Airah and I prepared some delicious herbal stews. Eat some before going through the Portal!"
                    )
                    HeroType.RAPHAEL -> listOf(
                        "Raphael, my darling sunshine! The sun warden blessings you weave are highly appreciated by everyone in town.",
                        "Sped-up spell recasts are marvelous, but remember to take deep breaths and rest, honey. Your cellular energy is precious.",
                        "Keep your brother Ezekiel from doing anything reckless. He thinks his steel armor makes him invincible, but even steel can falter!"
                    )
                    HeroType.AZRIN, HeroType.AZRAEL -> listOf(
                        "Azrin! Azrael! My beautiful nieces! Your mother Airah and I were just talking about how much you both have grown.",
                        "Your grandparents Alex and Jacqueline cherish your visits at the Family Cottage orchard. They talk of your lineage constantly.",
                        "Our family's light shines brightest when you four cousins - Azrin, Azrael, Ezekiel, and Raphael - stand and fight together!"
                    )
                    else -> listOf(
                        "Welcome, ${hero.displayName}! Take care of yourself out there in the $themeName.",
                        "Remember that life regeneration and armor are just as crucial as mighty strikes! Eat some herbal stew before you go.",
                        "Our family's light shines brightest when we all stand and fight together!"
                    )
                }
            }
            "Randy" -> {
                when (hero) {
                    HeroType.EZEKIEL -> listOf(
                        "Ezekiel, my boy. That golden cross shield has been reinforced with cobalt steel. If it loses alignment, bring it back immediately.",
                        "A paladin's shield is his life in the rifts of $themeName. I am proud to see you carrying the name of our guild forge with honor.",
                        "Keep your stance balanced, and strike with absolute conviction!"
                    )
                    HeroType.RAPHAEL -> listOf(
                        "Raphael, son. Your sun staff is finely attuned with focused lapis crystals, but do not neglect physical speed.",
                        "If the void-stalkers breach your solar circles, you must move like the wind to reposition. Your mother Christine worry-glares at me whenever you get hurt.",
                        "Stay alert out there, and let your light guide Ezekiel's path."
                    )
                    HeroType.AZRIN, HeroType.AZRAEL -> listOf(
                        "Ah, Azrin and Azrael! My powerful nieces. Your father Aljay's old sword was twice as heavy as both of your bows and staffs combined!",
                        "But I must admit, your swift spectral arrows and flame rings are impressively fast in clearing those $themeName hordes.",
                        "If your speed sandals need repair, or if you need extra steel studs for the Frost Ice Tundra, Randy's anvil is always warm for you!"
                    )
                    else -> listOf(
                        "Welcome, ${hero.displayName}! If your speed sandals or weapons need repair, Randy's anvil is always warm for you.",
                        "Clearing the $themeName hordes requires peak equipment. Keep your weapons reinforced!",
                        "Strike with absolute conviction and let your light guide the way."
                    )
                }
            }
            "Glaiza" -> {
                listOf(
                    "Hey there, ${hero.displayName}! Yes, it's your cool nimble cousin Glaiza! Ready to practice some high-speed parkour with me?",
                    "While your dad Aljay was always too heavy for swift agile running, we know that locomotion is the absolute key to surviving stage $stage of the $themeName!",
                    "If you are too slow, the gargoyles in the Castle Ruins and ice titans will surround you in seconds. Keep moving! That's my principal rule!"
                )
            }
            "Eufemia" -> {
                listOf(
                    "Listen closely, ${hero.displayName}. I am Eufemia, oldest elder of this sanctuary. I have seen five generations of family lineage defend this ground.",
                    "The spacetime coordinates of the $themeName rifts are shifting dangerously. The Overlord's final seal is beginning to fracture.",
                    "You must utilize my Altar of Synaptic Remixing to optimize your stats and refund upgrades. Proper talent tuning is your only salvation!"
                )
            }
            "Jocelyn" -> {
                listOf(
                    "Oh! Did you hear, ${hero.displayName}? Jacqueline was seen scolding Alex because he fell asleep again next to the portal well! Hahaha!",
                    "And Ezekiel was caught trying to stuff three entire roasted sweet potatoes inside his steel helmet so he could snack during battle! That's so like him!",
                    "They say the four of you cousins are the greatest adventurers of this generation. Oh, but keep it quiet, don't tell them I told you! Hehe!"
                )
            }
            "Keith" -> {
                listOf(
                    "Welcome to the training grounds, ${hero.displayName}! Flex those might stats. Obelisk training will keep you strong.",
                    "To increase your base power, walk up to Aljay and access the Town Upgrade sheets. Might Obelisk adds +5% base damage per level!"
                )
            }
            "Garrick" -> {
                listOf(
                    "Aha! A customer! Walk up to me and press OPEN BLACK MARKET to trade gear.",
                    "Or talk to Aljay to upgrade the Town Gold Market. Every upgrade increases passive gold yield by 2.7% per level!"
                )
            }
            "Elion" -> {
                listOf(
                    "Greetings, ${hero.displayName}. I manage the temporal Chrono Spire watchtower.",
                    "Upgrading the Chrono Spire structure increases your casting haste: -2% ability cooldown reduction per level!"
                )
            }
            "Selene" -> {
                listOf(
                    "May the celestial stars attune your aura, ${hero.displayName}.",
                    "Upgrading the Aura Obelisk structure expands your gem magnetic collection radius by +15dp per level!"
                )
            }
            "Ivan" -> {
                when (hero) {
                    HeroType.AZRIN, HeroType.AZRAEL -> listOf(
                        "Whoa, is that really Aljay's little girl? You've grown so much! I'm Ivan, one of your dad's oldest childhood friends.",
                        "I still remember when Aljay and I sneaked into the guild vault to 'borrow' training swords and got chased by the elder's sheep! He was always the bravest of us.",
                        "Your father always talked about your incredible archery and magic talents. Seeing you stand here today makes my heart swell with pride. Stay safe in the rifts, child!"
                    )
                    HeroType.EZEKIEL, HeroType.RAPHAEL -> listOf(
                        "Ah, you must be Randy's boy! You look just like your father, but you have your uncle Aljay's determined eyes. I'm Ivan, Aljay's childhood buddy.",
                        "Your uncle Aljay was a menace when we were kids. He once tried to duel a mountain bear with a wooden shield that your dad Randy made for him! We had to drag him back by his boots.",
                        "Aljay always bragged about his nephews Ezekiel and Raphael mastering the temple sentinel arts. Keep that shield raised high, son!"
                    )
                    else -> listOf(
                        "Hello there! I'm Ivan, a childhood friend of the legendary Aljay.",
                        "Your eyes hold the same spark of adventure that Aljay had when we were kids exploring the woods.",
                        "Go forth and bring honor to Agdao island!"
                    )
                }
            }
            "Louie" -> {
                when (hero) {
                    HeroType.AZRIN, HeroType.AZRAEL -> listOf(
                        "Hey there! I'm Louie, your dad's old partner-in-crime. We used to explore the caves of Agdao together!",
                        "Your dad Aljay once lost his pants to a wind-stalker because he tried to execute a double jump from a wet cliff. Don't tell him I told you!",
                        "He was always so proud of his daughters. Bring back some glory for the family, kiddo!"
                    )
                    HeroType.EZEKIEL, HeroType.RAPHAEL -> listOf(
                        "Well, look at you! You're Randy's boy, right? I'm Louie, Aljay's childhood friend.",
                        "Aljay, your uncle, once bet me 100 gold seeds that he could eat a whole basket of raw starfruit in one minute. He ended up with a stomachache for a week!",
                        "He always said his nephews would become the greatest shields of the kingdom. Don't let him down, okay?"
                    )
                    else -> listOf(
                        "Hey! I'm Louie, Aljay's old childhood companion.",
                        "Aljay always loved adventure. I see that same fire in your eyes.",
                        "Be careful out there, champion!"
                    )
                }
            }
            "Geeyo" -> {
                when (hero) {
                    HeroType.AZRIN, HeroType.AZRAEL -> listOf(
                        "Oh my, Azrin and Azrael! You both look so beautiful! I'm Geeyo, your dad's childhood friend. Yes, girls, Aljay wasn't always a serious guild leader!",
                        "He used to pick wild lilies from the orchard and leave them on my porch, claiming they were 'mystic herbs of power'. He was such a sweet, goofy boy.",
                        "Seeing his daughters become legendary slayers makes me so emotional. You carry his noble heart. Let me know if you need anything!"
                    )
                    HeroType.EZEKIEL, HeroType.RAPHAEL -> listOf(
                        "Hello boys! I'm Geeyo, a childhood friend of your uncle Aljay. You certainly inherited Randy's strong posture!",
                        "Aljay used to complain to me about how heavy Randy's early training armor was, but he wore it anyway just to show off in front of the village girls.",
                        "He talked about you two all the time with so much love. Keep shining your light, and protect your cousins!"
                    )
                    else -> listOf(
                        "Welcome! I'm Geeyo, Aljay's childhood friend.",
                        "Aljay's dream was to protect the entire Salmonan Kingdom. I'm glad you're carrying on his dream.",
                        "May the light guide your path!"
                    )
                }
            }
            "Paul" -> {
                when (hero) {
                    HeroType.AZRIN, HeroType.AZRAEL -> listOf(
                        "Greetings, young ladies! I'm Paul. Your dad Aljay and I grew up together right here on Agdao island.",
                        "We once tried to build a wooden boat to sail to the mainland Salmonan Kingdom, but it sank ten feet from the shore. Aljay laughed so hard he cried.",
                        "Your father was the most loyal friend anyone could ask for. Take care of yourselves in the rifts. The kingdom needs your light."
                    )
                    HeroType.EZEKIEL, HeroType.RAPHAEL -> listOf(
                        "Aha, the next generation of Slayers! I'm Paul, an old childhood friend of Aljay.",
                        "Your uncle Aljay once got stuck on top of the guild hall roof trying to save a lost pigeon. We had to wait for Randy to bring a ladder.",
                        "He always knew his nephews would carry on the guild's legacy. Stay strong and fight with honor!"
                    )
                    else -> listOf(
                        "Greetings! I'm Paul, Aljay's old friend.",
                        "We shared many laughs and adventures here in Malasugue Town.",
                        "Remember that courage is the key to victory!"
                    )
                }
            }
            "Gloria" -> {
                when (hero) {
                    HeroType.AZRIN -> listOf(
                        "Ah, Azrin, my precious great-granddaughter! You look so much like your mother Airah when she was a young apprentice at the Spire.",
                        "Your grandfather Alex says you've been shooting spectral arrows right into the center of the training targets! Keep that focus high, child.",
                        "Take my blessings with you into the $themeName (Stage $stage). The Leodones legacy is safe in your hands."
                    )
                    HeroType.AZRAEL -> listOf(
                        "Azrael, my sweet little fire-weaver! Let great-grandmother Gloria look at those amethyst robes. Still practicing the flame circles?",
                        "Your grandfather Alex worries about your wild spells, but I know you have perfect control of the ancestral forces. Just don't singe your cousin Mimi's hair!",
                        "Stay safe in the $themeName (Stage $stage). My prayers will shield you from the dark void."
                    )
                    HeroType.EZEKIEL -> listOf(
                        "Ezekiel, my brave strong boy! Randy's smithy must be keeping you very busy. Look at that golden plated armor!",
                        "Your mother Christine says you've been protecting your cousins on the battlefield with your giant return cross shield. That is the true heart of our family.",
                        "Be the shield for your sisters Azrin and Azrael in the $themeName (Stage $stage), Ezekiel. A true warrior protects their kin."
                    )
                    HeroType.RAPHAEL -> listOf(
                        "Raphael, my wise sun-priest! Your presence always brings such warmth to my old bones.",
                        "Christine tells me you've been refining the solar recasting tempo. Speed is key, but remember to let your light heal and guide your brother Ezekiel.",
                        "May the sun never set on your path through the $themeName (Stage $stage). Walk with grace, child."
                    )
                    else -> listOf(
                        "Welcome, ${hero.displayName}! I am Gloria, Aljay's grandmother. I have watched generations of our family protect these ancestral grounds.",
                        "The spacetime rifts of the $themeName (Stage $stage) are dangerous, but the light in your eyes tells me you are ready.",
                        "Carry our lineage with honor, and return to us safely!"
                    )
                }
            }
            "Fe Guzman" -> {
                when (hero) {
                    HeroType.AZRIN -> listOf(
                        "Oh, Azrin, hello sweetie! Aunt Fe Guzman was just talking to Sol about your incredible swiftness.",
                        "Have you been eating the orchard fruits? You need all the energy to draw that spectral bow!",
                        "If you see your father Aljay in town, tell him his aunt Fe expects him for dinner soon!"
                    )
                    HeroType.AZRAEL -> listOf(
                        "Azrael! Look at you, dear! Your purple wizard sleeves are full of void dust again!",
                        "Your father Aljay is so proud of your flame ring expansion. But do remember to stay close to your sister Azrin for cover.",
                        "Aunt Fe is drying some healing herbs for your journey into the $themeName (Stage $stage). Take care!"
                    )
                    HeroType.EZEKIEL -> listOf(
                        "Ezekiel! Goodness, you're getting taller and broader every day! Your father Randy's forge must be a heavy workout.",
                        "Your mother Christine keeps telling me to bake more sweet potatoes for your travel pack. You need the carbs to carry that shield!",
                        "Stand tall in the $themeName (Stage $stage), nephew. Protect the girls with that iron resolve!"
                    )
                    HeroType.RAPHAEL -> listOf(
                        "Raphael, my darling! Your solar light shines so brightly. It's always a peaceful day when you're around.",
                        "I heard from Christine that you've been studying the haste sand clocks. Don't stay up too late reading under that lamp!",
                        "Shine your sun ray blessings over Ezekiel's shoulder in the rifts of the $themeName (Stage $stage)."
                    )
                    else -> listOf(
                        "Hello, ${hero.displayName}! I am Fe Guzman, Aljay's aunt. Our clan's strength flows through you.",
                        "Attune your stats and gear at the town forge before stepping into the $themeName (Stage $stage).",
                        "Stay safe and fight with the honor of the Leodones clan!"
                    )
                }
            }
            "Mimi" -> {
                when (hero) {
                    HeroType.AZRIN -> listOf(
                        "Hey, cousin Azrin! Wow, your spectral bow is so shiny today! Can you teach me how to shoot three arrows at once?",
                        "Glaiza said you run as fast as the wind scout. I want to explore the $themeName (Stage $stage) with you someday!",
                        "Stay safe, cousin! Bring me back some colorful leaves if you find any!"
                    )
                    HeroType.AZRAEL -> listOf(
                        "Cousin Azrael! Oh, did you bring those cool flame rings? Can I try spinning one? Pretty please?",
                        "Grandma Gloria told me to stay away from your practice field so I don't get singed, but it looks so fun!",
                        "Don't let those scary void stalkers in the $themeName (Stage $stage) get you! Go get 'em, cousin!"
                    )
                    HeroType.EZEKIEL -> listOf(
                        "Cousin Ezekiel! Wow, that armor is so huge! Do you think I could fit inside it? I'd probably sink straight to the floor!",
                        "Jun said you tried to hide sweet potatoes inside your helmet again! Is that true? Hahaha!",
                        "Keep that massive return shield spinning, cousin! You're like a walking fortress!"
                    )
                    HeroType.RAPHAEL -> listOf(
                        "Cousin Raphael! Your sun warden staff is so pretty. It glows like a little star!",
                        "Can you cast a tiny sun ray to light up this dark corner? It's so cozy when you use your light.",
                        "Keep healing Ezekiel in the $themeName (Stage $stage), cousin! He always runs in headfirst!"
                    )
                    else -> listOf(
                        "Hey there, cousin! I'm Mimi! Wow, your weapons look so cool and sparkly!",
                        "Are you going to explore the Scorched Volcano or Frost Ice Tundra next at Stage $stage? It sounds so scary!",
                        "Bring me back some shimmering obsidian crystals or frozen ice stars if you find any! Stay safe, cousin!"
                    )
                }
            }
            "Tina" -> {
                when (hero) {
                    HeroType.AZRIN -> listOf(
                        "Hi, cousin Azrin! Glaiza and I were just discussing the best footwork for swift archery kiting.",
                        "The gargoyles in the Castle Ruins are incredibly fast, so speed is your absolute best defense!",
                        "Keep those speed sandals tightened, and never stop moving in the $themeName (Stage $stage)."
                    )
                    HeroType.AZRAEL -> listOf(
                        "Hey, cousin Azrael! Your flame rings are strong, but if you stand still while casting, you'll be an easy target!",
                        "Glaiza taught me some quick stepping tricks. You should try them to dodge those ice titans!",
                        "Let your magic flow while you slide across the rifts of the $themeName (Stage $stage)."
                    )
                    HeroType.EZEKIEL -> listOf(
                        "Cousin Ezekiel! Your heavy steel armor makes you strong, but don't let it slow your feet too much!",
                        "Locomotion is key even for a paladin. If you get surrounded in the $themeName (Stage $stage), use your shield bash to break free!",
                        "I'll ask Glaiza to show you some agility drills when you get back."
                    )
                    HeroType.RAPHAEL -> listOf(
                        "Cousin Raphael! Solar wardings are great, but have you tried casting them on the run?",
                        "Attune your Chrono sand clock haste upgrade. Lower cooldowns mean you can reposition and heal faster!",
                        "Stay nimble out there in the $themeName (Stage $stage). The void is unpredictable."
                    )
                    else -> listOf(
                        "Hello! I'm Tina, your cousin. It's so nice to have family visiting the residence.",
                        "Did you know our cousin Glaiza can run twice as fast as the wind runner scout? She taught me some quick stepping tricks!",
                        "Locomotion is the absolute key to surviving. Don't let the void monsters surround you at Stage $stage!"
                    )
                }
            }
            "Jun" -> {
                when (hero) {
                    HeroType.AZRIN -> listOf(
                        "Yo, cousin Azrin! I saw your arrows pierce right through those training dummies. That was awesome!",
                        "If you need someone to carry your spare quiver or hold your gold seeds, I'm your guy. Hehe!",
                        "Watch out for the void bats in the $themeName (Stage $stage). They hate bright light!"
                    )
                    HeroType.AZRAEL -> listOf(
                        "Yo, cousin Azrael! The flame rings you cast look like mini suns. It's so cool!",
                        "Aunt Fe scolds you for ash, but I think the scorched look makes you look like a legendary Overlord mage.",
                        "Don't burn down the orchard, and good luck in the $themeName (Stage $stage)!"
                    )
                    HeroType.EZEKIEL -> listOf(
                        "Yo, cousin Ezekiel! I tried lifting that golden shield of yours yesterday and nearly squashed my big toe!",
                        "I have no idea how you run around in that full steel plate. You're built like an absolute brick wall, man!",
                        "Let's grab some sweet potato stew when you're back from the $themeName (Stage $stage)!"
                    )
                    HeroType.RAPHAEL -> listOf(
                        "Yo, cousin Raphael! Your sun ray spells are insanely fast. How do you cast them so quickly?",
                        "I tried reading one of your spellbooks and got a headache in two seconds. You and Aunt Airah are the smart ones!",
                        "Shine that light bright in the $themeName (Stage $stage), cousin!"
                    )
                    else -> listOf(
                        "Yo, cousin! I'm Jun. If you need someone to help carry spare gold seeds, I'm your guy. Hehe!",
                        "Ezekiel's heavy shield nearly squashed my foot yesterday. I don't know how he charges straight in!",
                        "Take care out there in the rifts of the $themeName (Stage $stage)!"
                    )
                }
            }
            "Sol" -> {
                when (hero) {
                    HeroType.AZRIN -> listOf(
                        "Welcome back, Azrin, my sweet niece. I was just boiling some sweet potato stew in the cottage garden.",
                        "Your mother Airah worries about the dimensional rifts. Eat a warm bowl before you go through that portal.",
                        "Family is our ultimate shield, child. Look after your sister Azrael in the $themeName (Stage $stage)."
                    )
                    HeroType.AZRAEL -> listOf(
                        "Azrael, dear! Come eat some hot stew. You look like you've been working too hard with those flame rifts.",
                        "Your grandmother Jacqueline says you carry the true magical blood of our ancestors. Use it wisely, sweetie.",
                        "May the ancestral light guide you in the cold depths of the $themeName (Stage $stage)."
                    )
                    HeroType.EZEKIEL -> listOf(
                        "Ezekiel, my brave nephew! Look at you, wearing all that heavy armor. Come sit down and rest a bit.",
                        "Your mother Christine says you've been training all day. You need nourishment to maintain that strength!",
                        "Keep your cousins safe in the $themeName (Stage $stage), Ezekiel. That is the greatest duty of a Leodones paladin."
                    )
                    HeroType.RAPHAEL -> listOf(
                        "Raphael, my sweet child! Your sun rays bring such warmth to the residence garden.",
                        "Don't spend all your time reading those dusty magic scrolls. A fresh walk in the orchard is good for the soul.",
                        "Shine your healing light over your family in the $themeName (Stage $stage)."
                    )
                    else -> listOf(
                        "Welcome! I'm Sol, your aunt. We were just boiling some sweet potato stew in the garden.",
                        "Make sure you eat well and rest before walking through that cold sky portal again. Agdao island can be treacherous.",
                        "Family is our ultimate shield. Look after each other out there in the $themeName (Stage $stage)."
                    )
                }
            }
            "Melchor" -> {
                when (hero) {
                    HeroType.AZRIN -> listOf(
                        "Ah, Azrin. Your precision is improving. The spectral bow requires a steady hand and a calm mind.",
                        "We keep the outer borders of the residence secure from void leakage. Your father Aljay does the same in town.",
                        "Keep your distance from the monsters in the $themeName (Stage $stage). Use your speed to your advantage."
                    )
                    HeroType.AZRAEL -> listOf(
                        "Azrael. The fire magic you wield is powerful, but power without discipline is a danger to oneself.",
                        "Ensure you pace your spell recast tempo. The void rifts in the $themeName (Stage $stage) will punish any recklessness.",
                        "Listen to your sister Azrin's advice. She has a tactical mind."
                    )
                    HeroType.EZEKIEL -> listOf(
                        "Ezekiel, nephew. Your armor is sturdy, but a shield is only as good as the stance behind it.",
                        "Randy did a fine job with the cobalt steel reinforcement. Strike with absolute conviction when you throw that cross!",
                        "Defend the family line in the $themeName (Stage $stage). We count on you."
                    )
                    HeroType.RAPHAEL -> listOf(
                        "Raphael. Your sun warden path is noble. Healing the frontline while dealing radiant damage is a crucial balance.",
                        "Ensure you attune your haste sand clocks. Haste is a priest's greatest ally when the hordes close in.",
                        "May the sun guide your path in the depths of the $themeName (Stage $stage)."
                    )
                    else -> listOf(
                        "Ah, champion! Melchor here, your uncle. We keep the Leodones Residence secure from external void leakage.",
                        "The rift levels are rising in the $themeName (Stage $stage). Keep your weapons reinforced and your stance balanced.",
                        "Strike with absolute conviction and protect the realm."
                    )
                }
            }
            "Sam" -> {
                when (hero) {
                    HeroType.AZRIN -> listOf(
                        "Greetings, Azrin! I was just checking the runic alignments of our teleporter stones.",
                        "Your father Aljay runs the town guild, but we maintain the core defensive wards here.",
                        "Rely on your swift movement in the $themeName (Stage $stage). Sand clocks and speed sandals are key."
                    )
                    HeroType.AZRAEL -> listOf(
                        "Hello, Azrael! I feel the fiery mana radiating from your flame rings. Impressive output!",
                        "The spacetime lines in the $themeName (Stage $stage) are shifting. Use Eufemia's Altar to tune your stats if you feel a bottleneck.",
                        "Knowledge and preparation are the best shields against the void."
                    )
                    HeroType.EZEKIEL -> listOf(
                        "Ezekiel! That golden mail looks magnificent. Did Randy use cobalt steel or star iron for the plates?",
                        "Remember, paladin, physical might is enhanced by spiritual focus. Don't neglect your mana stats!",
                        "Keep that holy shield spinning in the rifts of the $themeName (Stage $stage)."
                    )
                    HeroType.RAPHAEL -> listOf(
                        "Raphael, my fellow scholar! Have you read the latest scrolls on solar eclipse casting speed?",
                        "Your sun ray zap has excellent recoil recovery. Combine it with the Chrono Spire's cooldown reduction for peak efficiency.",
                        "Let the light guide your research and your battle in the $themeName (Stage $stage)."
                    )
                    else -> listOf(
                        "Greetings, adventurer! I'm Sam, your uncle. We maintain the wards around the residence structures.",
                        "Stay focused, attune your elements at Eufemia's altar, and never lose your resolve.",
                        "The rifts of the $themeName (Stage $stage) require both power and wisdom to conquer."
                    )
                }
            }
            "Tito Boy" -> {
                when (hero) {
                    HeroType.AZRIN -> listOf(
                        "Aha, Azrin! Look at that archery stance! You've got the Leodones clan strength, no doubt!",
                        "Your father Aljay was just telling me how you cleared a whole legion of void bats with a single spectrum arrow. That's my girl!",
                        "Go make us proud in the $themeName (Stage $stage), sweetheart!"
                    )
                    HeroType.AZRAEL -> listOf(
                        "Azrael, my favorite little firestorm! Let me see those spell rings. Boom! Magnificent!",
                        "Don't listen to the serious elders, child. Keep blowing up those void monsters with your fire waves!",
                        "We're all cheering for you from the cabin orchard here. Stay safe in the $themeName (Stage $stage)!"
                    )
                    HeroType.EZEKIEL -> listOf(
                        "Ezekiel, my boy! You look like a walking mountain in that armor! Absolutely grand!",
                        "Your father Randy says your training drills are flawless. Protect your cousins out there, son.",
                        "Go show those void beasts in the $themeName (Stage $stage) what a Leodones paladin can do!"
                    )
                    HeroType.RAPHAEL -> listOf(
                        "Raphael! The sun priest of the family! Your radiant light always brightens up the residence.",
                        "I heard you've been helping the townsfolk with your healing rays. You have a good heart, nephew.",
                        "Keep your sun rays burning bright in the dark rifts of the $themeName (Stage $stage)!"
                    )
                    else -> listOf(
                        "Aha, champion! Tito Boy here! Look at that strong posture!",
                        "Your uncle Melchor and I know that your courage is the best in the realm.",
                        "Go make the family proud in the $themeName (Stage $stage), kiddo! We are all cheering for you."
                    )
                }
            }
            else -> listOf("Greetings, young traveler. May the thirty-three realms watch over your journey.")
        }
    }
}
