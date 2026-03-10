import SwiftUI

struct PatternBackground<Content: View>: View {
    let content: Content
    
    init(@ViewBuilder content: () -> Content) {
        self.content = content()
    }
    
    var body: some View {
        ZStack {
            // 1. Solid Dark Background
            Theme.zinc900.ignoresSafeArea()
            
            // 2. Glow Effects (Simplified)
            GeometryReader { geometry in
                // Top Right Glow
                Circle()
                    .fill(
                        RadialGradient(
                            gradient: Gradient(colors: [Theme.primary.opacity(0.15), .clear]),
                            center: .center,
                            startRadius: 0,
                            endRadius: 400
                        )
                    )
                    .frame(width: 800, height: 800)
                    .position(x: geometry.size.width + 100, y: -100)
                    .blur(radius: 60)
                
                // Bottom Left Glow
                Circle()
                    .fill(
                        RadialGradient(
                            gradient: Gradient(colors: [Theme.secondary.opacity(0.1), .clear]),
                            center: .center,
                            startRadius: 0,
                            endRadius: 300
                        )
                    )
                    .frame(width: 600, height: 600)
                    .position(x: -100, y: geometry.size.height + 100)
                    .blur(radius: 60)
            }
            .ignoresSafeArea()
            
            // 3. Content
            content
        }
    }
}
