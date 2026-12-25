//
// Copyright (c) 2026 Rachana R. All rights reserved.
//
// This file is part of Kimchii.
//
// Draws the app icon into every fixed-size image the two stores and older phones need.
// Run it from the project folder whenever the icon's design changes:
//
//     swift tools/make_icons.swift
//
// The design is the "Ink" icon: the K from the title font and a small dot, on the app's
// dark Ink colour. Android 8 and later do not use these images; they draw the same design
// from androidApp/src/main/res/drawable/ic_launcher_foreground.xml, so keep the two in step.
//

import CoreGraphics
import CoreText
import Foundation
import ImageIO

// MARK: - The design

/// The design is laid out on Android's 108 x 108 icon canvas, y pointing down, so that the
/// numbers here are the same ones as in ic_launcher_foreground.xml.
enum Design {
    /// Launchers show roughly the middle 72 of the 108 canvas. The images show exactly that part.
    static let visibleFrom: CGFloat = 18
    static let visibleSize: CGFloat = 72

    static let letter = "K"
    static let letterLeft: CGFloat = 29.5
    static let letterTop: CGFloat = 34
    static let letterHeight: CGFloat = 40

    static let dotCentre = CGPoint(x: 74, y: 69.5)
    static let dotRadius: CGFloat = 4.5

    static let ink = color(0x26215C)
    static let rose = color(0xD4537E)
    static let lime = color(0xC0DD97)

    static let fontFile = "shared/src/commonMain/composeResources/font/bricolage_800.ttf"
}

func color(_ rgb: Int) -> CGColor {
    CGColor(
        srgbRed: CGFloat((rgb >> 16) & 0xFF) / 255,
        green: CGFloat((rgb >> 8) & 0xFF) / 255,
        blue: CGFloat(rgb & 0xFF) / 255,
        alpha: 1
    )
}

/// The outline of the letter, straight from the font file, in font units.
func letterOutline() -> CGPath {
    guard let provider = CGDataProvider(url: URL(fileURLWithPath: Design.fontFile) as CFURL),
          let cgFont = CGFont(provider) else {
        fatalError("Cannot read \(Design.fontFile). Run this from the project folder.")
    }
    let font = CTFontCreateWithGraphicsFont(cgFont, 1000, nil, nil)
    var characters = Array(Design.letter.utf16)
    var glyphs = [CGGlyph](repeating: 0, count: characters.count)
    CTFontGetGlyphsForCharacters(font, &characters, &glyphs, characters.count)
    guard let outline = CTFontCreatePathForGlyph(font, glyphs[0], nil) else {
        fatalError("The font has no outline for \(Design.letter)")
    }
    return outline
}

// MARK: - Drawing

/// The outline an image is cut to. Stores and new phones cut the icon themselves and want a
/// full square; phones before Android 8 show the image exactly as it is.
enum Shape {
    case square
    case roundedSquare
    case circle
}

/// Draws the icon [size] pixels wide and tall.
///
/// - Parameter opaque: true leaves out transparency altogether, which the App Store insists on.
func drawIcon(size: Int, shape: Shape, opaque: Bool) -> CGImage {
    let alpha: CGImageAlphaInfo = opaque ? .noneSkipLast : .premultipliedLast
    guard let context = CGContext(
        data: nil,
        width: size,
        height: size,
        bitsPerComponent: 8,
        bytesPerRow: 0,
        space: CGColorSpace(name: CGColorSpace.sRGB)!,
        bitmapInfo: alpha.rawValue
    ) else { fatalError("Cannot create a \(size) pixel image") }

    let side = CGFloat(size)
    let whole = CGRect(x: 0, y: 0, width: side, height: side)

    switch shape {
    case .square:
        break
    case .roundedSquare:
        let inset = side * 0.04
        let corner = side * 0.2
        context.addPath(CGPath(
            roundedRect: whole.insetBy(dx: inset, dy: inset),
            cornerWidth: corner,
            cornerHeight: corner,
            transform: nil
        ))
        context.clip()
    case .circle:
        context.addEllipse(in: whole.insetBy(dx: side * 0.02, dy: side * 0.02))
        context.clip()
    }

    context.setFillColor(Design.ink)
    context.fill(whole)

    // From design units (y down, visible part only) to pixels (y up, as CoreGraphics counts).
    let pixelsPerUnit = side / Design.visibleSize
    func x(_ designX: CGFloat) -> CGFloat { (designX - Design.visibleFrom) * pixelsPerUnit }
    func y(_ designY: CGFloat) -> CGFloat {
        (Design.visibleFrom + Design.visibleSize - designY) * pixelsPerUnit
    }

    // The letter: scaled to its height in the design, its bottom-left corner put in place.
    let outline = letterOutline()
    let box = outline.boundingBoxOfPath
    let scale = Design.letterHeight * pixelsPerUnit / box.height
    context.saveGState()
    context.translateBy(x: x(Design.letterLeft), y: y(Design.letterTop + Design.letterHeight))
    context.scaleBy(x: scale, y: scale)
    context.translateBy(x: -box.minX, y: -box.minY)
    context.addPath(outline)
    context.setFillColor(Design.rose)
    context.fillPath()
    context.restoreGState()

    // The dot.
    let radius = Design.dotRadius * pixelsPerUnit
    context.setFillColor(Design.lime)
    context.fillEllipse(in: CGRect(
        x: x(Design.dotCentre.x) - radius,
        y: y(Design.dotCentre.y) - radius,
        width: radius * 2,
        height: radius * 2
    ))

    guard let image = context.makeImage() else { fatalError("Cannot finish the image") }
    return image
}

func save(_ image: CGImage, to path: String) {
    let url = URL(fileURLWithPath: path)
    try? FileManager.default.createDirectory(
        at: url.deletingLastPathComponent(),
        withIntermediateDirectories: true
    )
    guard let file = CGImageDestinationCreateWithURL(url as CFURL, "public.png" as CFString, 1, nil) else {
        fatalError("Cannot write \(path)")
    }
    CGImageDestinationAddImage(file, image, nil)
    guard CGImageDestinationFinalize(file) else { fatalError("Cannot write \(path)") }
    print("wrote \(path) (\(image.width) px)")
}

// MARK: - The images

// Android before version 8: one image per screen density, square-ish and round.
let androidRes = "androidApp/src/main/res"
let densities = ["mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192]
for (density, size) in densities.sorted(by: { $0.value < $1.value }) {
    save(
        drawIcon(size: size, shape: .roundedSquare, opaque: false),
        to: "\(androidRes)/mipmap-\(density)/ic_launcher.png"
    )
    save(
        drawIcon(size: size, shape: .circle, opaque: false),
        to: "\(androidRes)/mipmap-\(density)/ic_launcher_round.png"
    )
}

// iOS: one big square. The phone rounds the corners itself.
save(
    drawIcon(size: 1024, shape: .square, opaque: true),
    to: "iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/app-icon-1024.png"
)

// The Play Store listing: uploaded by hand in the Play Console, not built into the app.
save(drawIcon(size: 512, shape: .square, opaque: true), to: "store/play-icon-512.png")
