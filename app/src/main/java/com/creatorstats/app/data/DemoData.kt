package com.creatorstats.app.data

import java.util.Locale
import kotlin.math.abs
import kotlin.random.Random

/**
 * Fictional sample data used when no YouTube API key is configured.
 * All channels, names and numbers are invented. Videos and growth history are generated
 * deterministically from the channel id so they look the same every time.
 */
object DemoData {
    private const val DAY = 24L * 60 * 60 * 1000

    private fun channel(
        id: String, title: String, handle: String, description: String,
        subs: Long, views: Long, videos: Long, country: String, yearsOld: Int
    ) = Channel(
        id = id,
        title = title,
        handle = handle,
        description = description,
        thumbnailUrl = null,
        subscribers = subs,
        subscribersHidden = false,
        totalViews = views,
        videoCount = videos,
        country = country,
        publishedAtMs = System.currentTimeMillis() - yearsOld * 365L * DAY,
        uploadsPlaylistId = "demo"
    )

    val channels: List<Channel> = listOf(
        channel(
            "demo_nova", "Nova Tech Reviews", "@novatech",
            "Honest gadget reviews, deep dives and weekly tech news for curious people.",
            4_820_000, 1_240_000_000, 812, "US", 9
        ),
        channel(
            "demo_pixel", "Pixel & Pan", "@pixelandpan",
            "Cinematic travel films and behind the scenes camera tips from around the world.",
            2_150_000, 610_000_000, 344, "GB", 7
        ),
        channel(
            "demo_cook", "Cook Lab Kitchen", "@cooklab",
            "Science-backed recipes, kitchen experiments and 15 minute weeknight dinners.",
            7_340_000, 2_900_000_000, 1_204, "CA", 11
        ),
        channel(
            "demo_code", "Byte Size Code", "@bytesizecode",
            "Programming tutorials in bite-sized videos. Kotlin, Python, web and more.",
            1_380_000, 295_000_000, 468, "IN", 6
        ),
        channel(
            "demo_fit", "Stride Fitness", "@stridefit",
            "Follow along workouts, running plans and mobility routines for every level.",
            3_070_000, 880_000_000, 690, "AU", 8
        ),
        channel(
            "demo_space", "Orbit Explained", "@orbitexplained",
            "Space exploration, astronomy and physics explained with beautiful animation.",
            9_610_000, 3_450_000_000, 275, "DE", 10
        ),
        channel(
            "demo_play", "Pocket Pixel Games", "@pocketpixel",
            "Indie game reviews, speedruns and relaxing playthroughs. New video every day.",
            5_260_000, 2_100_000_000, 2_310, "JP", 12
        ),
        channel(
            "demo_money", "Penny Wise", "@pennywise",
            "Personal finance made simple: budgeting, investing basics and money habits.",
            960_000, 188_000_000, 391, "GB", 5
        )
    )

    fun search(query: String): List<Channel> {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return channels
        val matches = channels.filter {
            it.title.lowercase(Locale.ROOT).contains(q) ||
                (it.handle ?: "").lowercase(Locale.ROOT).contains(q) ||
                it.description.lowercase(Locale.ROOT).contains(q)
        }
        // Show something for any query so the app can be explored fully in demo mode
        return if (matches.isNotEmpty()) matches else listOf(generated(query.trim()))
    }

    private fun generated(name: String): Channel {
        val r = Random(name.lowercase(Locale.ROOT).hashCode())
        val title = name.split(" ").filter { it.isNotBlank() }
            .joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
        val subs = (20_000 + r.nextInt(3_000_000)).toLong()
        val videos = (40 + r.nextInt(700)).toLong()
        return channel(
            id = "demo_gen_" + abs(name.lowercase(Locale.ROOT).hashCode()),
            title = title,
            handle = "@" + name.lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }.take(20),
            description = "Sample channel generated for \"$title\" in demo mode.",
            subs = subs,
            views = subs * (60L + r.nextInt(300)),
            videos = videos,
            country = "US",
            yearsOld = 2 + r.nextInt(8)
        )
    }

    fun find(id: String): Channel? = channels.firstOrNull { it.id == id }

    fun recentVideos(channel: Channel, count: Int = 15): List<Video> {
        val r = Random(channel.id.hashCode())
        val avg = (channel.totalViews / channel.videoCount.coerceAtLeast(1)).coerceAtLeast(1000)
        val now = System.currentTimeMillis()
        var age = 1.0
        return List(count) { i ->
            age += 2.0 + r.nextDouble() * 4.0
            val recencyBoost = 1.3 - i * 0.04
            val views = (avg * (0.4 + r.nextDouble() * 1.3) * recencyBoost).toLong().coerceAtLeast(500)
            Video(
                id = "${channel.id}_r$i",
                title = videoTitle(r, channel),
                thumbnailUrl = null,
                publishedAtMs = now - (age * DAY).toLong(),
                views = views,
                likes = (views * (0.03 + r.nextDouble() * 0.04)).toLong(),
                comments = (views * (0.002 + r.nextDouble() * 0.004)).toLong()
            )
        }
    }

    fun popularVideos(channel: Channel, count: Int = 10): List<Video> {
        val r = Random(channel.id.hashCode() + 7)
        val avg = (channel.totalViews / channel.videoCount.coerceAtLeast(1)).coerceAtLeast(1000)
        val now = System.currentTimeMillis()
        return List(count) { i ->
            val views = (avg * (14.0 - i * 1.1) * (0.8 + r.nextDouble() * 0.4)).toLong().coerceAtLeast(2000)
            Video(
                id = "${channel.id}_p$i",
                title = videoTitle(r, channel),
                thumbnailUrl = null,
                publishedAtMs = now - (60 + r.nextInt(1600)) * DAY,
                views = views,
                likes = (views * (0.035 + r.nextDouble() * 0.04)).toLong(),
                comments = (views * (0.002 + r.nextDouble() * 0.004)).toLong()
            )
        }.sortedByDescending { it.views }
    }

    /** 12 monthly points ending at today's subscriber count. */
    fun subscriberHistory(channel: Channel): List<SubPoint> {
        val r = Random(channel.id.hashCode() + 13)
        val now = System.currentTimeMillis()
        val monthlyGrowth = 0.012 + r.nextDouble() * 0.025
        return List(12) { i ->
            val monthsAgo = 11 - i
            val trend = Math.pow(1 + monthlyGrowth, -monthsAgo.toDouble())
            val noise = if (monthsAgo == 0) 1.0 else 1.0 + (r.nextDouble() - 0.5) * 0.008
            SubPoint(now - monthsAgo * 30L * DAY, (channel.subscribers * trend * noise).toLong())
        }
    }

    private val adjectives = listOf(
        "Ultimate", "Honest", "Surprising", "Quick", "Complete", "Brutal", "Beginner's", "Secret", "Epic", "Simple"
    )
    private val nouns = listOf(
        "Guide", "Review", "Challenge", "Breakdown", "Tutorial", "Experiment", "Showdown", "Q&A", "Tour", "Masterclass"
    )

    private fun videoTitle(r: Random, channel: Channel): String {
        val topic = channel.title.split(" ").first()
        return "${adjectives[r.nextInt(adjectives.size)]} $topic ${nouns[r.nextInt(nouns.size)]} #${100 + r.nextInt(900)}"
    }
}
