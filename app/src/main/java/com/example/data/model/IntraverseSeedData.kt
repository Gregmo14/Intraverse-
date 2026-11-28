package com.example.data.model

object IntraverseSeedData {

    const val UNIVERSE_HEBREW_METAL = "univ_hebrew_metal"
    const val UNIVERSE_POST_MODERNCORE = "univ_post_moderncore"
    const val UNIVERSE_ALT_ROCK = "univ_alt_rock"
    const val UNIVERSE_COUNTRY = "univ_country"
    const val UNIVERSE_HIP_HOP = "univ_hip_hop"

    val AR_CRITERIA_NAMES: List<String> = listOf(
        "1. Overall Songwriting",
        "2. Originality",
        "3. Lyrical Quality",
        "4. Vocal Performance",
        "5. Vocal Identity",
        "6. Guitar Construction",
        "7. Bass Arrangement",
        "8. Drum Arrangement",
        "9. Song Structure",
        "10. Dynamics & Transitions",
        "11. Production & Mix",
        "12. Commercial & Audience Potential",
        "13. Overall Professional Competitiveness",
    )

    val RELEASE_READINESS_OPTIONS: List<String> = listOf(
        "Early Development",
        "Structural Revision Needed",
        "Demo / Pre-Production",
        "Mix & Vocal Polish",
        "Release Ready",
    )

    val CHARACTERISTIC_TAGS: List<String> = listOf(
        "Guitar Construction",
        "Guitar Tone",
        "Low-Tuned",
        "Riff Movement",
        "Bass Weight",
        "Drum Patterns",
        "Groove",
        "Vocal Character",
        "Vocal Delivery",
        "Melody",
        "Chorus Construction",
        "Breakdown Construction",
        "Arrangement",
        "Song Structure",
        "Dynamics",
        "Production",
        "Lyrics",
        "Emotional Character",
        "Melodic Contrast",
        "Conversational Phrasing",
    )

    val WRITEOUS_INSTRUMENTAL_RULES: List<String> = listOf(
        "1. Low-tuned, muscular guitar foundations.",
        "2. Aggressive riff construction with actual movement.",
        "3. Hard-hitting drums and bass.",
        "4. Strong rhythmic identity.",
        "5. Organic transitions and dynamic buildup.",
        "6. Large, memorable melodic hooks.",
        "7. Sharp contrasts between restrained and aggressive sections.",
        "8. Strategic use of screaming.",
        "9. Genuinely crushing breakdowns.",
        "10. Instrumental arrangements that support emotional & lyrical content.",
    )

    val WRITEOUS_EXCLUSIONS: List<String> = listOf(
        "No constant chugging",
        "No continuous wall of sound",
        "No generic metalcore templates",
        "No polished pop-metal production",
        "No decorative heavy guitars over pop-rock",
        "No generic alternative-rock substitutions",
        "No automatic preference for screaming over melody",
        "No unnecessary atmospheric introductions",
        "No generic cinematic descriptions replacing instrumentation",
    )

    val WRITEOUS_VOCAL_IDENTITY: List<String> = listOf(
        "Male British-influenced baritone/tenor character",
        "Dark, slightly nasal, gritty tone & thick chest resonance",
        "McKinnon-style chest grit + Oli Sykes-style darker strained edge",
        "Conversational verses, snarled transitions, full-chest melodic belts",
        "Strategic aggressive screams — never default generic metalcore",
        "Natural breath, strain, human imperfections & loose conversational phrasing",
    )

    val LYRIC_WRITING_PRINCIPLES: List<String> = listOf(
        "Write the way an actual person speaks — conversational, lived-in, unforced",
        "Avoid generic AI expressions, clichés (ghosts/shadows), and predictable rhymes",
        "Do not turn every emotional song into sadness or self-pity",
        "Allow humor, contradiction, confidence, frustration, and '&' where natural",
        "Final choruses may evolve lyrically rather than repeating verbatim",
        "Never automatically overwrite earlier lyric revisions",
    )

    val EQ_PRESETS: List<EqualizerPreset> = listOf(
        EqualizerPreset("Flat", listOf(0, 0, 0, 0, 0)),
        EqualizerPreset("Post-Moderncore Punch", listOf(350, 150, -100, 300, 200)),
        EqualizerPreset("Vocal Chest & Grit", listOf(-100, 150, 350, 250, 100)),
        EqualizerPreset("Sub & Kick Weight", listOf(500, 250, -150, 100, 150)),
        EqualizerPreset("Acoustic & Story", listOf(100, 0, 200, 250, 300)),
        EqualizerPreset("Studio Reference", listOf(50, 50, 0, 100, 100)),
    )

    fun defaultUniverses(userId: String): List<Pair<String, Map<String, Any>>> = listOf(
        UNIVERSE_HEBREW_METAL to mapOf(
            "userId" to userId,
            "name" to "Hebrew Metal / Post-Hardcore",
            "slug" to "hebrew-metal-post-hardcore",
            "description" to "Protected creative reference universe for Hebrew heavy/post-hardcore compositions. Never auto-merged or polluted by external genres.",
            "rulesSummary" to "Protected territory. Manual reference selection only into designated Crossover Workspaces; original universe stays untouched.",
            "exclusions" to listOf("No automatic blending", "No auto-injected unrelated artists"),
            "protectedUniverse" to true,
            "systemDefault" to true,
            "accentHex" to "#38BDF8",
        ),
        UNIVERSE_POST_MODERNCORE to mapOf(
            "userId" to userId,
            "name" to "Post-Moderncore",
            "slug" to "post-moderncore",
            "description" to "Primary heavy creative identity (Writeous): low-tuned muscular guitars, rhythmic movement, melodic vulnerability inside heaviness, and crushing contrast.",
            "rulesSummary" to WRITEOUS_INSTRUMENTAL_RULES.joinToString("\n"),
            "exclusions" to WRITEOUS_EXCLUSIONS,
            "protectedUniverse" to false,
            "systemDefault" to true,
            "accentHex" to "#8B5CF6",
        ),
        UNIVERSE_ALT_ROCK to mapOf(
            "userId" to userId,
            "name" to "Alternative / Modern Rock",
            "slug" to "alternative-modern-rock",
            "description" to "Separate melodic, accessible, emotionally engaging modern rock environment (Seether, Shinedown, Dayseeker).",
            "rulesSummary" to "Independent melodic rock environment. Does not inherit Post-Moderncore rules.",
            "exclusions" to listOf("Do not force Post-Moderncore breakdowns"),
            "protectedUniverse" to false,
            "systemDefault" to true,
            "accentHex" to "#10B981",
        ),
        UNIVERSE_COUNTRY to mapOf(
            "userId" to userId,
            "name" to "Country / Mainstream Songwriting",
            "slug" to "country-mainstream-songwriting",
            "description" to "Songwriting & storytelling laboratory (Garth Brooks, Alan Jackson, Morgan Wallen, Luke Combs). Study conversational hooks & structure.",
            "rulesSummary" to "Study storytelling, conversational lyrics, vocal phrasing, and hooks without auto-adding country instrumentation to other universes.",
            "exclusions" to listOf("No automatic country instrumentation crossover"),
            "protectedUniverse" to false,
            "systemDefault" to true,
            "accentHex" to "#F59E0B",
        ),
        UNIVERSE_HIP_HOP to mapOf(
            "userId" to userId,
            "name" to "Hip-Hop / Rhythm",
            "slug" to "hip-hop-rhythm",
            "description" to "Cadence, flow, internal rhyme, attitude, and rhythmic variation laboratory (J. Cole, JID, early Kanye West, Tory Lanez, Dave East, 50 Cent).",
            "rulesSummary" to "Study cadence, pocket, wordplay, and rhythmic phrasing without automatically turning rock songs into rap.",
            "exclusions" to listOf("Do not auto-convert rock tracks into rap"),
            "protectedUniverse" to false,
            "systemDefault" to true,
            "accentHex" to "#EC4899",
        ),
    )

    fun defaultInfluences(userId: String): List<Pair<String, Map<String, Any>>> = listOf(
        "inf_adtr" to influenceMap(
            userId, UNIVERSE_POST_MODERNCORE, "A Day To Remember", "Homesick / What Separates Me From You",
            listOf("Chorus Construction", "Breakdown Construction", "Melodic Contrast", "Riff Movement"),
            listOf("Full-Chest Belts", "Strategic Screams"), listOf("Drop C Punch", "Octave Hooks"),
            "Sharp flips from anthemic pop-punk choruses into crushing halftime breakdowns.",
            "Core Writeous DNA: balance immediacy and grit without sacrificing riff movement."
        ),
        "inf_bmth" to influenceMap(
            userId, UNIVERSE_POST_MODERNCORE, "Bring Me The Horizon", "Sempiternal / Post Human",
            listOf("Vocal Character", "Dynamics", "Production", "Emotional Character"),
            listOf("Dark Strained Edge", "Snarled Transitions", "Chest Grit"), listOf("Low-Tuned Muscular", "Sub Layering"),
            "Builds atmospheric tension into explosive choruses while keeping electronic texture subordinate to guitars.",
            "Reference for Oli Sykes-style strained emotional edge and dynamic vocal contrast."
        ),
        "inf_silverstein" to influenceMap(
            userId, UNIVERSE_POST_MODERNCORE, "Silverstein", "Discovering the Waterfront / Dead Reflection",
            listOf("Guitar Construction", "Melody", "Song Structure", "Dynamics"),
            listOf("Clean/Scream Duality", "Urgent Phrasing"), listOf("Interlocking Dual Guitars", "Octave Leads"),
            "Seamless transitions between vulnerable clean passages and urgent post-hardcore peaks.",
            "Study how twin guitar lines carry counter-melody during verses."
        ),
        "inf_ptv" to influenceMap(
            userId, UNIVERSE_POST_MODERNCORE, "Pierce The Veil", "Collide With the Sky",
            listOf("Riff Movement", "Drum Patterns", "Arrangement", "Emotional Character"),
            listOf("High-Intensity Dynamics", "Sharp Contrast"), listOf("Syncopated Lead Riffs", "Tight Palm Mutes"),
            "Unconventional transitions and intricate rhythmic guitar movement instead of static chugs.",
            "Study rhythmic guitar movement and unexpected tempo/feel pivots."
        ),
        "inf_seether" to influenceMap(
            userId, UNIVERSE_ALT_ROCK, "Seether", "Finding Beauty in Negative Spaces",
            listOf("Vocal Delivery", "Dynamics", "Bass Weight", "Chorus Construction"),
            listOf("Gritty Baritone", "Restrained-to-Explosive"), listOf("Thick Mid-Range Crunch"),
            "Quiet, moody verses opening into wide, chest-driven choruses.",
            "Reference for raw vocal grit and unpolished emotional weight."
        ),
        "inf_shinedown" to influenceMap(
            userId, UNIVERSE_ALT_ROCK, "Shinedown", "The Sound of Madness",
            listOf("Chorus Construction", "Vocal Character", "Song Structure", "Production"),
            listOf("Full-Chest Belt", "Commanding Delivery"), listOf("Arena Rock Foundations"),
            "Direct hook architecture and unmistakable chorus lift.",
            "Study pre-chorus tension release into huge singable refrains."
        ),
        "inf_dayseeker" to influenceMap(
            userId, UNIVERSE_ALT_ROCK, "Dayseeker", "Dark Sun / Sleeptalk",
            listOf("Melody", "Vocal Character", "Production", "Emotional Character"),
            listOf("Soulful Tenor", "Intimate Breathy Verse"), listOf("Ambient Low-End Support"),
            "Space-conscious modern production giving vocals room to breathe before heavy drops.",
            "Study vocal phrasing and restraint before chorus impact."
        ),
        "inf_garth" to influenceMap(
            userId, UNIVERSE_COUNTRY, "Garth Brooks", "No Fences",
            listOf("Lyrics", "Song Structure", "Chorus Construction", "Emotional Character"),
            listOf("Conversational Storytelling"), listOf("Acoustic Rhythm Frame"),
            "Narrative escalation where final choruses deliver a payoff twist.",
            "Study storytelling economy and emotional payoff in final choruses."
        ),
        "inf_alan" to influenceMap(
            userId, UNIVERSE_COUNTRY, "Alan Jackson", "Don't Rock the Jukebox",
            listOf("Lyrics", "Melody", "Vocal Delivery"),
            listOf("Unforced Baritone", "Conversational Phrasing"), listOf("Clean Economy"),
            "Zero wasted words; melodies feel natural like spoken conversation.",
            "Reference for honest, unforced conversational lyric phrasing."
        ),
        "inf_morgan" to influenceMap(
            userId, UNIVERSE_COUNTRY, "Morgan Wallen", "Dangerous / One Thing at a Time",
            listOf("Chorus Construction", "Groove", "Lyrics", "Melody"),
            listOf("Raspy Conversational Hook"), listOf("Rhythmic Strumming Pocket"),
            "Tight rhythmic phrasing and immediate, memorable hook placement.",
            "Study how conversational specifics create relatable hooks."
        ),
        "inf_luke" to influenceMap(
            userId, UNIVERSE_COUNTRY, "Luke Combs", "This One's for You",
            listOf("Vocal Delivery", "Chorus Construction", "Lyrics"),
            listOf("Power Chest Resonance"), listOf("Driving Rhythm"),
            "Blue-collar directness and undeniable chorus lift.",
            "Study chorus vocal lift and lyrical directness."
        ),
        "inf_jcole" to influenceMap(
            userId, UNIVERSE_HIP_HOP, "J. Cole", "2014 Forest Hills Drive",
            listOf("Lyrics", "Vocal Delivery", "Groove", "Song Structure"),
            listOf("Conversational Cadence", "Dynamic Pocket"), listOf("Soulful Sample Chop"),
            "Storytelling cadence shifting effortlessly between laid-back conversation and sharp emphasis.",
            "Study breath control, internal rhyme placement, and narrative pacing."
        ),
        "inf_jid" to influenceMap(
            userId, UNIVERSE_HIP_HOP, "JID", "The Forever Story",
            listOf("Groove", "Vocal Delivery", "Riff Movement", "Lyrics"),
            listOf("Poly-Rhythmic Flow", "Rapid Cadence Shifts"), listOf("Percussive Pocket"),
            "Syncopated vocal cadence treating voice like a lead percussion instrument.",
            "Study rhythmic subdivisions and sudden pocket switches."
        ),
        "inf_kanye" to influenceMap(
            userId, UNIVERSE_HIP_HOP, "Kanye West (Early)", "The College Dropout / Late Registration",
            listOf("Production", "Arrangement", "Song Structure", "Lyrics"),
            listOf("Confident Humor", "Self-Aware Delivery"), listOf("Warm Sample Architecture"),
            "Bold arrangement contrasts, humor & vulnerability side-by-side.",
            "Study arrangement surprise and balancing wit with real emotion."
        ),
        "inf_tory" to influenceMap(
            userId, UNIVERSE_HIP_HOP, "Tory Lanez", "Alone at Prom / Chixtape",
            listOf("Melody", "Vocal Delivery", "Production"),
            listOf("Melodic Cadence", "Falsetto-to-Rap Switch"), listOf("80s Synth Texture"),
            "Seamless blending of melodic hook phrasing and rhythmic pocket.",
            "Study melodic cadence bends over driving mid-tempo grooves."
        ),
        "inf_dave_east" to influenceMap(
            userId, UNIVERSE_HIP_HOP, "Dave East", "Survival",
            listOf("Lyrics", "Vocal Character", "Groove"),
            listOf("Gritty Baritone Pocket"), listOf("Boom-Bap Weight"),
            "Grounded, lived-in storytelling with steady, authoritative rhythmic control.",
            "Study unadorned vocal authority and grounded detail."
        ),
        "inf_50cent" to influenceMap(
            userId, UNIVERSE_HIP_HOP, "50 Cent", "Get Rich or Die Tryin'",
            listOf("Chorus Construction", "Groove", "Vocal Delivery"),
            listOf("Minimalist Hook Authority", "Laid-Back Threat"), listOf("Sparse Heavy Low-End"),
            "Economical hooks where space around the beat creates massive attitude.",
            "Study how space and vocal restraint make hooks hit harder."
        ),
    )

    private fun influenceMap(
        userId: String,
        universeId: String,
        artist: String,
        albumOrSong: String,
        tags: List<String>,
        vocalTags: List<String>,
        guitarTags: List<String>,
        structureNotes: String,
        studyNotes: String,
    ): Map<String, Any> = mapOf(
        "userId" to userId,
        "universeId" to universeId,
        "artistName" to artist,
        "albumOrSong" to albumOrSong,
        "characteristicTags" to tags,
        "vocalStyleTags" to vocalTags,
        "guitarToneTags" to guitarTags,
        "structureNotes" to structureNotes,
        "studyNotes" to studyNotes,
    )

    fun defaultAlbums(userId: String): List<Pair<String, Map<String, Any>>> = listOf(
        "album_who_are_you_now" to mapOf(
            "userId" to userId,
            "universeId" to UNIVERSE_POST_MODERNCORE,
            "catalogueGroup" to "Writeous",
            "title" to "Who Are You Now",
            "releaseFormat" to AlbumFormat.EP.name,
            "status" to AlbumStatus.WRITING.name,
            "concept" to "An honest 4-track emotional arc moving from fragmented doubt toward self-understanding.",
            "description" to "Flagship Writeous Post-Moderncore EP balancing restrained, conversational verses with chest-belt choruses and earned Drop C breakdowns.",
            "albumNotes" to "The goal is to move from confusion toward self-understanding.\n\nThe first half should feel unstable & restless.\n\nThe second half should feel more resolved without losing weight.",
            "artworkNotes" to "Obsidian grain texture with torn analog oscilloscope waveforms and muted violet light bleed.",
            "releaseNotes" to "Sequence Track 1 ('Who Are You Now') straight into 'Static Between The Stations' with minimal silence; close on 'Still Here' after the final breakdown resolves.",
            "targetTrackCount" to 4L,
            "themes" to listOf("Identity", "Isolation", "Transformation"),
            "songThemeMap" to mapOf(
                "proj_who_are_you_now" to listOf("Identity"),
                "proj_writeous_1" to listOf("Isolation"),
                "proj_still_here" to listOf("Identity", "Transformation"),
            ),
            "trackIds" to listOf("proj_who_are_you_now", "proj_writeous_1", "proj_still_here"),
            "referenceTrackIds" to listOf("bundled_writeous_riff"),
        ),
        "album_spilled_ink" to mapOf(
            "userId" to userId,
            "universeId" to UNIVERSE_ALT_ROCK,
            "catalogueGroup" to "Spilled Ink",
            "title" to "Spilled Ink",
            "releaseFormat" to AlbumFormat.ALBUM.name,
            "status" to AlbumStatus.CONCEPT.name,
            "concept" to "Story-driven modern rock LP anchored in small concrete objects, late-night drives, and unvarnished human dialogue.",
            "description" to "Separated Alternative / Modern Rock album project prioritizing vocal room dynamics, organic drums, and zero heavy-metalcore clichés.",
            "albumNotes" to "Keep arrangements spacious in the verses so the storytelling lands before choruses widen.",
            "artworkNotes" to "Close-up of ink bleeding into coarse cotton paper under warm porchlight amber.",
            "releaseNotes" to "Aiming for 10 cohesive songs rather than filler. Evaluate every candidate against honest repeat-listen potential.",
            "targetTrackCount" to 10L,
            "themes" to listOf("Memory", "Quiet Honesty", "Turning Points"),
            "songThemeMap" to mapOf(
                "proj_spilled_ink_1" to listOf("Memory", "Quiet Honesty"),
            ),
            "trackIds" to listOf("proj_spilled_ink_1"),
            "referenceTrackIds" to listOf("bundled_alt_acoustic"),
        ),
    )

    fun defaultProjects(userId: String): List<Pair<String, Map<String, Any>>> = listOf(
        "proj_who_are_you_now" to mapOf(
            "userId" to userId,
            "universeId" to UNIVERSE_POST_MODERNCORE,
            "albumId" to "album_who_are_you_now",
            "catalogueGroup" to "Writeous",
            "releaseType" to ReleaseType.EP.name,
            "songStatus" to SongStatus.COMPLETE.name,
            "title" to "Who Are You Now",
            "concept" to "EP opener confronting the mirror after outgrowing old versions of yourself.",
            "currentLyrics" to "[Verse 1]\nHalf-read notebooks stacked beside the bed\nTrying to remember which version of me said what I said\n\n[Chorus]\nSo who are you now when the noise drops out?\nNo crowd in the room, no one left to shout\nJust the person staring back from the glass in the dark\nStill carrying every single scar & spark",
            "songStructure" to "Intro (0:00-0:15 clean guitar motif) -> Verse 1 -> Chorus 1 -> Verse 2 -> Chorus 2 -> Bridge -> Final Chorus",
            "instrumentalDirection" to "Drop C octave lead carrying counter-melody over tight palm-muted verse pocket.",
            "vocalDirection" to "Conversational chest voice opening into full-chest gritty belt on 'who are you now'.",
            "productionDirection" to "Dry upfront vocal; guitars bloom wide on chorus downbeat.",
            "notes" to "Track 1 anchor for Identity theme.",
            "referenceTrackIds" to listOf("bundled_writeous_riff"),
            "crossoverUniverseIds" to emptyList<String>(),
            "targetBpm" to 142L,
            "targetKey" to "D Minor",
            "demoCount" to 1L,
            "revisionCount" to 1L,
            "estimatedDurationMs" to 218000L,
            "arScores" to listOf(9L, 8L, 9L, 8L, 9L, 8L, 8L, 8L, 9L, 8L, 8L, 8L, 8L),
            "arStrengths" to "Immediate chorus hook & clear thematic anchor for the EP.",
            "arWeaknesses" to "Bridge lyric could hit slightly harder before final drop.",
            "arOpportunities" to "Test vocal harmony on line 4 of final chorus.",
            "arGenrePositioning" to "Post-Moderncore (Writeous EP Opener)",
            "arReferenceComparisons" to "Silverstein urgency meets ADTR chorus clarity",
            "arRepeatListen" to "High — hook returns cleanly",
            "arReleaseReadiness" to "Mix & Vocal Polish",
            "arHonestAssessment" to "Strongest opener candidate for Who Are You Now EP.",
        ),
        "proj_writeous_1" to mapOf(
            "userId" to userId,
            "universeId" to UNIVERSE_POST_MODERNCORE,
            "albumId" to "album_who_are_you_now",
            "catalogueGroup" to "Writeous",
            "releaseType" to ReleaseType.EP.name,
            "songStatus" to SongStatus.COMPLETE.name,
            "title" to "Static Between The Stations",
            "concept" to "Restrained, conversational verses building into a wide chest-belt chorus and an earned Drop C halftime breakdown.",
            "currentLyrics" to "[Verse 1]\nDashboard glowing 2:14, coffee gone cold in the cup\nYou talk like you're packing a suitcase, I talk like I'm fixing a truck\nBoth of us stubborn & fluent in saying the opposite thing\n\n[Pre-Chorus]\nDon't lower your voice like you're sparing my pride\nJust say what you came here to say\n\n[Chorus]\nThere's static between the stations & nowhere to hide\nI'm biting my tongue till the wires collide\nIf we're burning the bridge, let it light up the sky\nDon't leave me half-broken & call it goodbye\n\n[Breakdown]\nTear the drywall down — I'm done speaking polite",
            "songStructure" to "Intro (0:00-0:12 tight riff) -> Verse 1 (bass + dry vocal) -> Pre (snare build) -> Chorus 1 (wide guitars + chest belt) -> Verse 2 -> Chorus 2 -> Breakdown (halftime Drop C) -> Final Chorus (evolved last line)",
            "instrumentalDirection" to "Drop C muscular guitars; Verse 1 drops guitars to bass & tight kick/rimshot pocket so vocal grit leads; Chorus explodes with octave layers; Breakdown uses syncopated bends instead of static chugs.",
            "vocalDirection" to "Conversational, slightly nasal British-influenced baritone/tenor on verses with audible breath; snarled transition into pre-chorus; full-chest grit belt on chorus; strategic scream only on breakdown entry.",
            "productionDirection" to "Dry, intimate verse room; wide dual-tracked rhythm guitars in chorus without burying snare crack; zero generic cinematic pads.",
            "notes" to "Check Focus Mode metronome at 138 BPM for verse phrasing.",
            "referenceTrackIds" to listOf("bundled_writeous_riff"),
            "crossoverUniverseIds" to emptyList<String>(),
            "targetBpm" to 138L,
            "targetKey" to "C Minor",
            "demoCount" to 1L,
            "revisionCount" to 1L,
            "estimatedDurationMs" to 224000L,
            "arScores" to listOf(8L, 8L, 9L, 8L, 8L, 9L, 8L, 8L, 8L, 9L, 7L, 8L, 8L),
            "arStrengths" to "Strong conversational lyric tone (& natural cadence); clear contrast between sparse verse and heavy chorus.",
            "arWeaknesses" to "Bridge-to-final-chorus transition needs a sharper vocal snare pickup.",
            "arOpportunities" to "Rewrite final chorus second half to resolve the suitcase metaphor.",
            "arGenrePositioning" to "Post-Moderncore (Writeous flagship identity)",
            "arReferenceComparisons" to "BMTH dynamic contrast meets ADTR chorus hook weight",
            "arRepeatListen" to "High — chorus hook sticks on first pass",
            "arReleaseReadiness" to "Demo / Pre-Production",
            "arHonestAssessment" to "Solid structural bones; needs a live vocal take in Focus Mode to test chest-belt strain on line 3 of chorus.",
        ),
        "proj_still_here" to mapOf(
            "userId" to userId,
            "universeId" to UNIVERSE_POST_MODERNCORE,
            "albumId" to "album_who_are_you_now",
            "catalogueGroup" to "Writeous",
            "releaseType" to ReleaseType.EP.name,
            "songStatus" to SongStatus.IN_PROGRESS.name,
            "title" to "Still Here",
            "concept" to "Closing resolution track — honest resilience without sugarcoating the cost.",
            "currentLyrics" to "[Verse 1]\nThe floor still creaks in the hallway at night\nSame chipped paint by the kitchen light\n\n[Chorus Draft]\nStill here, still standing in the wreckage I survived\nNot fixed, not flawless — just finally alive",
            "songStructure" to "Half-time Verse -> Lift -> Big Melodic Chorus -> Post-Chorus Riff -> Resolved Outro",
            "instrumentalDirection" to "Open chord voicings in Drop C letting low string ring under clean lead.",
            "vocalDirection" to "Unforced vulnerable opening building into proud chest-resonance sustain.",
            "productionDirection" to "Allow natural room decay on final chord.",
            "notes" to "Needs Verse 2 and Focus Mode rough vocal take.",
            "referenceTrackIds" to listOf("bundled_writeous_riff"),
            "crossoverUniverseIds" to emptyList<String>(),
            "targetBpm" to 126L,
            "targetKey" to "A Minor",
            "demoCount" to 0L,
            "revisionCount" to 1L,
            "estimatedDurationMs" to 205000L,
            "arScores" to List(13) { 0L },
            "arStrengths" to "",
            "arWeaknesses" to "Verse 2 & demo missing.",
            "arOpportunities" to "Enter Focus Mode to write Verse 2 and capture first vocal idea.",
            "arGenrePositioning" to "Post-Moderncore (EP Closer)",
            "arReferenceComparisons" to "Dayseeker space + Writeous low-tuned guitars",
            "arRepeatListen" to "Pending full chorus arrangement",
            "arReleaseReadiness" to "Early Development",
            "arHonestAssessment" to "Chorus hook feels earned as EP closer; finish Verse 2 before scoring.",
        ),
        "proj_spilled_ink_1" to mapOf(
            "userId" to userId,
            "universeId" to UNIVERSE_ALT_ROCK,
            "albumId" to "album_spilled_ink",
            "catalogueGroup" to "Spilled Ink",
            "releaseType" to ReleaseType.ALBUM.name,
            "songStatus" to SongStatus.DRAFT.name,
            "title" to "Porchlight Receipt",
            "concept" to "Mid-tempo melodic rock story built around a small concrete detail.",
            "currentLyrics" to "[Verse 1]\nLeft the receipt on the counter, ink fading under the mug\nThree dollars short of a promise & two towns away from a shrug",
            "songStructure" to "Acoustic/clean intro -> Verse 1 -> Chorus -> Verse 2 -> Bridge -> Final Chorus",
            "instrumentalDirection" to "Clean chiming arpeggios in verse, warm mid-range crunch in chorus.",
            "vocalDirection" to "Intimate baritone storytelling in verses, sustained chest resonance in chorus.",
            "productionDirection" to "Organic room drums, minimal compression so dynamic lift hits naturally.",
            "notes" to "Keep separated from Writeous heavy identity.",
            "referenceTrackIds" to listOf("bundled_alt_acoustic"),
            "crossoverUniverseIds" to emptyList<String>(),
            "targetBpm" to 92L,
            "targetKey" to "G Major",
            "demoCount" to 0L,
            "revisionCount" to 1L,
            "estimatedDurationMs" to 198000L,
            "arScores" to listOf(7L, 7L, 8L, 0L, 0L, 6L, 6L, 6L, 7L, 7L, 0L, 7L, 6L),
            "arStrengths" to "Memorable concrete imagery in opening two lines.",
            "arWeaknesses" to "Vocal and mix dimensions unassessed (no full vocal demo recorded yet).",
            "arOpportunities" to "Record rough vocal demo in Focus Mode before scoring vocal performance.",
            "arGenrePositioning" to "Alternative / Modern Rock",
            "arReferenceComparisons" to "Seether verse restraint + Dayseeker space",
            "arRepeatListen" to "Promising — hook phrasing pending",
            "arReleaseReadiness" to "Early Development",
            "arHonestAssessment" to "Strong lyrical seed; record a vocal idea first so vocal scores reflect real audio.",
        ),
    )
}
