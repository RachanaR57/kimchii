//
//  Copyright (c) 2026 Rachana R. All rights reserved.
//
//  This file is part of Kimchii.
//

import UIKit
import SwiftUI
import Shared

/// Puts the shared Kotlin UI inside SwiftUI. The whole app is drawn by that one view controller.
struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Self.Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Self.Context) {
        // Nothing to do: the shared UI keeps itself up to date.
    }
}

/// The app's only SwiftUI screen. It fills the display, including the areas around the notch,
/// because the shared UI adds its own padding there.
struct ContentView: View {
    var body: some View {
        ComposeView()
            .ignoresSafeArea()
    }
}
