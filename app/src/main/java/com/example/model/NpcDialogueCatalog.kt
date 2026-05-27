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
            else -> listOf("Greetings, young traveler. May the thirty-three realms watch over your journey.")
        }
    }
}
