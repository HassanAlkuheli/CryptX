import SwiftUI

struct Theme {
    static let primary = Color(hex: 0xFF10B981)        // Emerald-500
    static let primaryVariant = Color(hex: 0xFF059669) // Emerald-600
    static let primaryLight = Color(hex: 0xFF34D399)   // Emerald-400
    
    static let secondary = Color(hex: 0xFFFFD93D)      // Gold/Yellow
    static let accent = Color(hex: 0xFF00D9FF)         // Cyan
    
    static let zinc900 = Color(hex: 0xFF18181B)
    static let zinc700 = Color(hex: 0xFF3F3F46)
    
    static let background = zinc900
    static let surface = zinc700
    static let surfaceVariant = Color(hex: 0xFF52525B)
    static let surfaceCard = zinc700
    
    static let onBackground = Color.white
    static let onSurface = Color.white
    static let textPrimary = Color.white
    static let textSecondary = Color(hex: 0xFFB0B0B0)
    static let textMuted = Color(hex: 0xFF6B7280)
    
    static let error = Color(hex: 0xFFEF4444)
    static let success = Color(hex: 0xFF10B981)
    
    static let onPrimary = Color.white
    
    static let navBackground = Color(hex: 0xFF18181B) // Assuming same as background
    static let navItemUnselected = Color.gray
}

extension Color {
    init(hex: UInt, alpha: Double = 1) {
        self.init(
            .sRGB,
            red: Double((hex >> 16) & 0xff) / 255,
            green: Double((hex >> 08) & 0xff) / 255,
            blue: Double((hex >> 00) & 0xff) / 255,
            opacity: alpha
        )
    }
}
