package com.yourbrand.cinetime.data.repository

import com.yourbrand.cinetime.data.model.*

object PreseededLibrary {
    val movies = listOf(
        Movie(
            id = 27205,
            title = "Inception",
            originalTitle = "Inception",
            posterPath = "https://images.unsplash.com/photo-1536440136628-849c177e76a1?w=500",
            backdropPath = "https://images.unsplash.com/photo-1489599849927-2ee91cede3ba?w=1000",
            overview = "Cobb, a skilled thief who commits corporate espionage by infiltrating the sub-conscious of his targets, is offered a chance to regain his old life as payment for a task considered to be impossible: 'inception', the implantation of another person's idea into a target's subconscious.",
            genres = listOf(Genre(28, "Action"), Genre(878, "Sci-Fi"), Genre(12, "Adventure")),
            runtime = 148,
            releaseDate = "2010-07-16",
            status = "Released",
            voteAverage = 8.4,
            voteCount = 34500,
            popularity = 120.5,
            imdbId = "tt1375666",
            homepage = "https://www.warnerbros.com/movies/inception",
            productionCompanies = listOf(ProductionCompany(999, "Legendary Pictures", null, "US")),
            spokenLanguages = listOf(SpokenLanguage("English", "English")),
            productionCountries = listOf(ProductionCountry("US", "United States"))
        ),
        Movie(
            id = 157336,
            title = "Interstellar",
            originalTitle = "Interstellar",
            posterPath = "https://images.unsplash.com/photo-1451187580459-43490279c0fa?w=500",
            backdropPath = "https://images.unsplash.com/photo-1446776811953-b23d57bd21aa?w=1000",
            overview = "The adventures of a group of explorers who make use of a newly discovered wormhole to surpass the limitations on human space travel and conquer the vast distances involved in an interstellar voyage.",
            genres = listOf(Genre(12, "Adventure"), Genre(18, "Drama"), Genre(878, "Sci-Fi")),
            runtime = 169,
            releaseDate = "2014-11-05",
            status = "Released",
            voteAverage = 8.4,
            voteCount = 32000,
            popularity = 150.2,
            imdbId = "tt0816692",
            homepage = "https://www.warnerbros.com/movies/interstellar",
            productionCompanies = listOf(ProductionCompany(999, "Paramount Pictures", null, "US")),
            spokenLanguages = listOf(SpokenLanguage("English", "English")),
            productionCountries = listOf(ProductionCountry("US", "United States"))
        ),
        Movie(
            id = 693134,
            title = "Dune: Part Two",
            originalTitle = "Dune: Part Two",
            posterPath = "https://images.unsplash.com/photo-1547483238-f400e65ccd56?w=500",
            backdropPath = "https://images.unsplash.com/photo-1509198397868-475647b2a1e5?w=1000",
            overview = "Follow the mythic journey of Paul Atreides as he unites with Chani and the Fremen while on a path of revenge against the conspirators who destroyed his family. Facing a choice between the love of his life and the fate of the known universe, he endeavors to prevent a terrible future only he can foresee.",
            genres = listOf(Genre(878, "Sci-Fi"), Genre(12, "Adventure")),
            runtime = 166,
            releaseDate = "2024-02-27",
            status = "Released",
            voteAverage = 8.3,
            voteCount = 4500,
            popularity = 220.4,
            imdbId = "tt15239678",
            homepage = "https://www.dunemovie.com",
            productionCompanies = listOf(ProductionCompany(999, "Legendary Entertainment", null, "US")),
            spokenLanguages = listOf(SpokenLanguage("English", "English")),
            productionCountries = listOf(ProductionCountry("US", "United States"))
        ),
        Movie(
            id = 324857,
            title = "Spider-Man: Into the Spider-Verse",
            originalTitle = "Spider-Man: Into the Spider-Verse",
            posterPath = "https://images.unsplash.com/photo-1635805737707-575885ab0820?w=500",
            backdropPath = "https://images.unsplash.com/photo-1607604276583-eef5d076aa5f?w=1000",
            overview = "Struggling to find his place in the world while juggling school and friends, Brooklyn teenager Miles Morales is unexpectedly bitten by a genetically modified spider and develops unique superpowers. After witnessing the death of Spider-Man, Miles takes on the mantle, only to discover there are others like him from alternative dimensions.",
            genres = listOf(Genre(16, "Animation"), Genre(28, "Action"), Genre(12, "Adventure")),
            runtime = 117,
            releaseDate = "2018-12-06",
            status = "Released",
            voteAverage = 8.4,
            voteCount = 14000,
            popularity = 98.4,
            imdbId = "tt4633694",
            homepage = "https://www.sonypictures.com/movies/spidermanintothespiderverse",
            productionCompanies = listOf(ProductionCompany(999, "Sony Pictures Animation", null, "US")),
            spokenLanguages = listOf(SpokenLanguage("English", "English")),
            productionCountries = listOf(ProductionCountry("US", "United States"))
        )
    )

    val tvShows = listOf(
        TVShow(
            id = 1396,
            name = "Breaking Bad",
            originalName = "Breaking Bad",
            posterPath = "https://images.unsplash.com/photo-1594909122845-11baa439b7bf?w=500",
            backdropPath = "https://images.unsplash.com/photo-1568832359672-e36cf5d74f54?w=1000",
            overview = "Walter White, a chemistry teacher, discovers that he has cancer and decides to get into the meth-making business to repay his medical debts. His priorities begin to change when he partners with Jesse Pinkman.",
            genres = listOf(Genre(18, "Drama"), Genre(80, "Crime")),
            firstAirDate = "2008-01-20",
            status = "Ended",
            voteAverage = 8.9,
            voteCount = 13000,
            popularity = 180.3,
            imdbId = "tt0903747",
            numberOfSeasons = 2,
            numberOfEpisodes = 20,
            seasons = listOf(
                Season(
                    id = 3572,
                    name = "Season 1",
                    seasonNumber = 1,
                    episodeCount = 7,
                    airDate = "2008-01-20",
                    posterPath = "https://images.unsplash.com/photo-1594909122845-11baa439b7bf?w=500",
                    episodes = listOf(
                        Episode(1001, "Pilot", "Walter White, a high school chemistry teacher, is diagnosed with inoperable lung cancer. He decides to secure his family's financial future by producing meth with a former student.", 1, 1, "2008-01-20", null, 8.5),
                        Episode(1002, "Cat's in the Bag...", "Walt and Jesse try to dispose of the two bodies in the RV, which becomes increasingly complicated when one of them is revealed to be alive.", 2, 1, "2008-01-27", null, 8.3),
                        Episode(1003, "And the Bag's in the River", "Walt is forced to decide whether or not to kill Krazy-8. Meanwhile, Marie believes Walter Jr. is smoking marijuana and asks Hank to scare him straight.", 3, 1, "2008-02-10", null, 8.4)
                    )
                ),
                Season(
                    id = 3573,
                    name = "Season 2",
                    seasonNumber = 2,
                    episodeCount = 13,
                    airDate = "2009-03-08",
                    posterPath = "https://images.unsplash.com/photo-1594909122845-11baa439b7bf?w=500",
                    episodes = listOf(
                        Episode(1004, "Seven Thirty-Eight", "Walt and Jesse realize they are in over their heads with the cartel leader Tuco Salamanca, who has kidnapped them.", 1, 2, "2009-03-08", null, 8.5),
                        Episode(1005, "Grilled", "Hank leads a search for the missing Walt, while Walt and Jesse plan their escape from Tuco's remote desert shack.", 2, 2, "2009-03-15", null, 8.8)
                    )
                )
            )
        ),
        TVShow(
            id = 66732,
            name = "Stranger Things",
            originalName = "Stranger Things",
            posterPath = "https://images.unsplash.com/photo-1508700115892-45ecd05ae2ad?w=500",
            backdropPath = "https://images.unsplash.com/photo-1518709268805-4e9042af9f23?w=1000",
            overview = "When a young boy vanishes, a small town uncovers a mystery involving secret experiments, terrifying supernatural forces and one strange little girl.",
            genres = listOf(Genre(18, "Drama"), Genre(10765, "Sci-Fi & Fantasy"), Genre(9648, "Mystery")),
            firstAirDate = "2016-07-15",
            status = "Returning Series",
            voteAverage = 8.6,
            voteCount = 16000,
            popularity = 210.6,
            imdbId = "tt4574334",
            numberOfSeasons = 1,
            numberOfEpisodes = 8,
            seasons = listOf(
                Season(
                    id = 79435,
                    name = "Season 1",
                    seasonNumber = 1,
                    episodeCount = 8,
                    airDate = "2016-07-15",
                    posterPath = "https://images.unsplash.com/photo-1508700115892-45ecd05ae2ad?w=500",
                    episodes = listOf(
                        Episode(2001, "Chapter One: The Vanishing of Will Byers", "On his way home from a friend's house, young Will sees something terrifying. Nearby, a sinister secret lurks in the depths of a government lab.", 1, 1, "2016-07-15", null, 8.4),
                        Episode(2002, "Chapter Two: The Weirdo on Maple Street", "Lucas, Mike and Dustin try to talk to the girl they found in the woods. Hopper questions an anxious Joyce about a phone call.", 2, 1, "2016-07-15", null, 8.2),
                        Episode(2003, "Chapter Three: Holly, Jolly", "An increasingly concerned Nancy looks for Barb. Joyce believes Will is trying to communicate with her via flashing Christmas lights.", 3, 1, "2016-07-15", null, 8.5)
                    )
                )
            )
        )
    )

    fun getCredits(id: Int, isMovie: Boolean): Credits {
        return if (isMovie) {
            Credits(
                cast = listOf(
                    CastMember(1, "Leonardo DiCaprio", "Cobb", "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=150", 99.0),
                    CastMember(2, "Joseph Gordon-Levitt", "Arthur", "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=150", 80.0),
                    CastMember(3, "Elliot Page", "Ariadne", "https://images.unsplash.com/photo-1539571696357-5a69c17a67c6?w=150", 75.0)
                ),
                crew = listOf(
                    CrewMember(10, "Christopher Nolan", "Director", "Directing", "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=150")
                )
            )
        } else {
            Credits(
                cast = listOf(
                    CastMember(4, "Bryan Cranston", "Walter White", "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=150", 98.0),
                    CastMember(5, "Aaron Paul", "Jesse Pinkman", "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=150", 85.0)
                ),
                crew = listOf(
                    CrewMember(11, "Vince Gilligan", "Writer", "Writing", "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=150")
                )
            )
        }
    }

    fun getVideos(id: Int, isMovie: Boolean): VideoResults {
        return VideoResults(
            results = listOf(
                Video("vid123", "YoBXhU_4X6A", "Official Trailer", "YouTube", "Trailer")
            )
        )
    }
}
