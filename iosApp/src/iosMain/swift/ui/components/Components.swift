import SwiftUI

struct PrimaryButton: View {
    let text: String
    let onClick: () -> Void
    var enabled: Bool = true
    
    var body: some View {
        Button(action: onClick) {
            Text(text)
                .font(.system(size: 16, weight: .semibold))
                .foregroundColor(Theme.onPrimary)
                .frame(maxWidth: .infinity)
                .frame(height: 52)
                .background(enabled ? Theme.primary : Theme.primary.opacity(0.5))
                .cornerRadius(12)
        }
        .disabled(!enabled)
    }
}

struct SecondaryButton: View {
    let text: String
    let onClick: () -> Void
    var enabled: Bool = true

    var body: some View {
        Button(action: onClick) {
            Text(text)
                .font(.system(size: 16, weight: .semibold))
                .foregroundColor(Theme.primary)
                .frame(maxWidth: .infinity)
                .frame(height: 52)
                .background(Color.clear)
                .overlay(
                    RoundedRectangle(cornerRadius: 12)
                        .stroke(Theme.primary, lineWidth: 1.5)
                )
                .cornerRadius(12)
        }
        .disabled(!enabled)
        .opacity(enabled ? 1.0 : 0.5)
    }
}

struct ScreenHeader: View {
    let title: String
    let onBackClick: () -> Void

    var body: some View {
        HStack(spacing: 12) {
            Button(action: onBackClick) {
                Image(systemName: "chevron.left")
                    .font(.system(size: 18, weight: .semibold))
                    .foregroundColor(Theme.onBackground)
                    .frame(width: 40, height: 40)
                    .background(Theme.surfaceCard)
                    .clipShape(Circle())
            }

            Text(title)
                .font(.system(size: 20, weight: .bold))
                .foregroundColor(Theme.onBackground)

            Spacer()
        }
        .padding(.horizontal, 20)
        .padding(.vertical, 16)
    }
}

// FORMATTER HELPER
func formatCurrency(_ value: Double) -> String {
    let formatter = NumberFormatter()
    formatter.numberStyle = .currency
    formatter.currencySymbol = "$" // Assuming USD
    formatter.maximumFractionDigits = 2
    return formatter.string(from: NSNumber(value: value)) ?? "$\(value)"
}

struct BalanceCard: View {
    let balance: Double
    let percentageChange: Double
    let onTransactionClick: (() -> Void)?
    
    var body: some View {
        VStack(spacing: 12) {
            HStack(alignment: .top) {
                Text("Current Balance")
                    .font(.system(size: 13, weight: .medium))
                    .foregroundColor(Theme.textSecondary)
                
                Spacer()
                
                if let onTransactionClick = onTransactionClick {
                    Button(action: onTransactionClick) {
                        Image(systemName: "paperplane.fill") // Icons.Filled.Send
                            .font(.system(size: 18))
                            .foregroundColor(Theme.onBackground)
                            .frame(width: 40, height: 40)
                            .background(
                                LinearGradient(
                                    colors: [Theme.primary.opacity(0.3), Theme.primary.opacity(0.2)],
                                    startPoint: .top,
                                    endPoint: .bottom
                                )
                            )
                            .clipShape(Circle())
                    }
                }
            }
            
            Text(formatCurrency(balance))
                .font(.system(size: 36, weight: .bold))
                .foregroundColor(Theme.onBackground)
                .kerning(-1)
            
            // Percentage Chip
            HStack(spacing: 4) {
                Image(systemName: percentageChange >= 0 ? "arrow.up.right" : "arrow.down.right")
                    .font(.system(size: 12))
                Text("\(String(format: "%.1f", abs(percentageChange)))%")
                    .font(.system(size: 12, weight: .medium))
            }
            .padding(.horizontal, 8)
            .padding(.vertical, 4)
            .background(percentageChange >= 0 ? Theme.success.opacity(0.2) : Theme.error.opacity(0.2))
            .foregroundColor(percentageChange >= 0 ? Theme.success : Theme.error)
            .cornerRadius(16)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .padding(24)
        .background(Color.clear) // Transparent container
        .overlay(
            RoundedRectangle(cornerRadius: 16)
                .stroke(Theme.primary, lineWidth: 1)
        )
        .clipShape(RoundedRectangle(cornerRadius: 16))
    }
}

struct AssetItemData: Identifiable {
    let id = UUID()
    let symbol: String
    let name: String
    let quantity: Double
    let value: Double
    let change: Double
}

struct AssetItem: View {
    let asset: AssetItemData
    
    var body: some View {
        HStack {
            // Icon + Name
            HStack(spacing: 12) {
                CryptoIcon(symbol: asset.symbol)
                
                VStack(alignment: .leading) {
                    Text(asset.name)
                        .font(.system(size: 14, weight: .semibold))
                        .foregroundColor(Theme.onSurface)
                    Text(asset.symbol)
                        .font(.system(size: 12))
                        .foregroundColor(Theme.textSecondary)
                }
            }
            
            Spacer()
            
            // Mini Chart (Center)
            MiniChart(isPositive: asset.change >= 0)
                .frame(width: 80, height: 30)
            
            Spacer()
            
            // Value + Change
            VStack(alignment: .trailing) {
                Text(formatCurrency(asset.value))
                    .font(.system(size: 14, weight: .bold))
                    .foregroundColor(Theme.onSurface)
                
                Text("\(asset.change >= 0 ? "+" : "")\(String(format: "%.1f", asset.change))%")
                    .font(.system(size: 12, weight: .medium))
                    .foregroundColor(asset.change >= 0 ? Theme.success : Theme.error)
            }
        }
        .padding(16)
        .background(Color.clear)
        .overlay(
            RoundedRectangle(cornerRadius: 12)
                .stroke(Theme.zinc700, lineWidth: 1)
        )
    }
}

struct CryptoIcon: View {
    let symbol: String
    
    var body: some View {
        ZStack {
            Circle()
                .fill(Theme.surfaceVariant)
                .frame(width: 40, height: 40)
            
            Text(String(symbol.prefix(1)))
                .font(.system(size: 16, weight: .bold))
                .foregroundColor(Theme.onSurface)
        }
    }
}

struct MiniChart: View {
    let isPositive: Bool
    
    var body: some View {
        // Simplified chart representation
        Path { path in
            let points = [0.0, 0.4, 0.2, 0.6, 0.3, 0.8, 0.5]
            let stepX = 80.0 / Double(points.count - 1)
            let height = 30.0
            
            path.move(to: CGPoint(x: 0, y: height * (1 - points[0])))
            
            for i in 1..<points.count {
                let x = Double(i) * stepX
                let y = height * (1 - points[i])
                path.addLine(to: CGPoint(x: x, y: y))
            }
        }
        .stroke(isPositive ? Theme.success : Theme.error, lineWidth: 2)
    }
}

struct DashboardHeader: View {
    let userName: String
    let onSettingsClick: () -> Void
    
    var body: some View {
        HStack(alignment: .center) {
            HStack(spacing: 12) {
                // Avatar
                ZStack {
                    Circle()
                        .fill(Theme.surfaceCard)
                        .frame(width: 48, height: 48)
                    Text(String(userName.prefix(1)).uppercased())
                        .font(.system(size: 20, weight: .bold))
                        .foregroundColor(Theme.onBackground)
                }
                
                Text("Hello \(userName)")
                    .font(.system(size: 20, weight: .bold))
                    .foregroundColor(Theme.onBackground)
            }
            
            Spacer()
            
            Button(action: onSettingsClick) {
                Image(systemName: "gearshape.fill") // Icons.Filled.Settings
                    .font(.system(size: 20))
                    .foregroundColor(Theme.onBackground)
                    .frame(width: 40, height: 40)
                    .background(Theme.surfaceCard)
                    .clipShape(Circle())
            }
        }
        .padding(.horizontal, 20)
        .padding(.top, 45) // safe area padding usually handled by view, but here adding manual top
        .padding(.bottom, 10)
    }
}
