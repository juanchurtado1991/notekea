package app.notekea.feature.cards.di

import app.notekea.feature.cards.data.GhostCardsReader
import app.notekea.feature.cards.data.GhostChoicesReader
import app.notekea.feature.cards.domain.changing.ReplaceCardUseCase
import app.notekea.feature.cards.domain.changing.RewriteCardUseCase
import app.notekea.feature.cards.domain.making.CardsReader
import app.notekea.feature.cards.domain.making.ChoicesReader
import app.notekea.feature.cards.domain.making.MakeCardsUseCase
import app.notekea.feature.cards.domain.making.MakeChoicesUseCase
import app.notekea.feature.cards.domain.study.AnswerCardUseCase
import app.notekea.feature.cards.domain.study.ReadDeckUseCase
import app.notekea.feature.cards.presentation.StudyViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val cardsModule = module {
    factory<CardsReader> { GhostCardsReader() }
    factory<ChoicesReader> { GhostChoicesReader() }
    factoryOf(::MakeCardsUseCase)

    factory { MakeChoicesUseCase(llmEngine = get(), reader = get()) }

    factoryOf(::ReadDeckUseCase)
    factoryOf(::AnswerCardUseCase)
    factoryOf(::RewriteCardUseCase)
    factoryOf(::ReplaceCardUseCase)

    viewModel { parameters ->
        StudyViewModel(
            vaultPath = parameters.get(),
            readDeck = get(),
            answerCard = get(),
            makeChoices = get(),
            rewriteCard = get(),
            replaceCard = get(),
            localCalendar = get(),
            clock = get()
        )
    }
}
