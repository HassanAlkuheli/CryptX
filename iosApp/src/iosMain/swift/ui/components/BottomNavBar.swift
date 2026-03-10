import SwiftUI

enum NavItem {
    case home, charts, transaction, settings, profile
}

struct BottomNavBar: View {
    let selectedItem: NavItem
    let onItemSelected: (NavItem) -> Void
    
    var body: some View {
        ZStack {
            // Background with curve
            RoundedRectangle(cornerRadius: 24)
                .fill(
                    LinearGradient(
                        colors: [Theme.navBackground.opacity(0.98), Theme.navBackground],
                        startPoint: .top,
                        endPoint: .bottom
                    )
                )
                .edgesIgnoringSafeArea(.bottom) // Extend to bottom
            
            HStack(spacing: 0) {
                NavBarItem(
                    icon: selectedItem == .home ? "house.fill" : "house",
                    isSelected: selectedItem == .home,
                    action: { onItemSelected(.home) }
                )
                
                NavBarItem(
                    icon: selectedItem == .charts ? "star.fill" : "star",
                    isSelected: selectedItem == .charts,
                    action: { onItemSelected(.charts) }
                )
                
                TransactionNavItem(
                    isSelected: selectedItem == .transaction,
                    action: { onItemSelected(.transaction) }
                )
                
                NavBarItem(
                    icon: selectedItem == .settings ? "gearshape.fill" : "gearshape",
                    isSelected: selectedItem == .settings,
                    action: { onItemSelected(.settings) }
                )
                
                NavBarItem(
                    icon: selectedItem == .profile ? "person.fill" : "person",
                    isSelected: selectedItem == .profile,
                    action: { onItemSelected(.profile) }
                )
            }
            .padding(.bottom, 30) // Lift up from bottom safe area
            .padding(.horizontal, 24)
            .padding(.top, 10)
        }
        .frame(height: 90)
    }
}

struct NavBarItem: View {
    let icon: String // System image name
    let isSelected: Bool
    let action: () -> Void
    
    var body: some View {
        Button(action: action) {
            Image(systemName: icon)
                .font(.system(size: 26))
                .foregroundColor(isSelected ? Theme.primary : Theme.navItemUnselected)
                .frame(maxWidth: .infinity)
                .frame(height: 48)
        }
    }
}

struct TransactionNavItem: View {
    let isSelected: Bool
    let action: () -> Void
    
    var body: some View {
        Button(action: action) {
            ZStack {
                Circle()
                    .fill(Theme.primary)
                    .frame(width: 56, height: 56)
                
                Image(systemName: "arrow.clockwise") // Refresh icon substitute
                    .font(.system(size: 28))
                    .foregroundColor(.white)
            }
        }
        .frame(maxWidth: .infinity)
        .offset(y: -20) // Pop out effect
    }
}
