import SwiftUI

struct LandingScreen: View {
    let onCreateWallet: () -> Void
    let onImportWallet: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            Spacer().frame(height: 80)

            // Logo
            HStack(spacing: 0) {
                Text("Crypt")
                    .font(.system(size: 56, weight: .bold))
                    .foregroundColor(Theme.onBackground)
                Text("X")
                    .font(.system(size: 56, weight: .bold))
                    .foregroundColor(Theme.primary)
            }

            Spacer().frame(height: 40)

            // Hero image placeholder
            HStack {
                Spacer()
                Image(systemName: "bitcoinsign.circle.fill")
                    .resizable()
                    .aspectRatio(contentMode: .fit)
                    .foregroundColor(Theme.primary)
                    .scaleEffect(2)
                    .offset(x: -60)
                    .frame(maxHeight: .infinity)
            }
            .frame(maxHeight: UIScreen.main.bounds.height * 0.35)

            Spacer().frame(height: 16)

            // Hero Text
            VStack(alignment: .leading, spacing: 12) {
                Text("Jump start your")
                    .font(.system(size: 40, weight: .regular))
                    .foregroundColor(Theme.onBackground)

                Text("crypto portfolio")
                    .font(.system(size: 40, weight: .bold))
                    .foregroundColor(Theme.primary)

                Text("Take your investment portfolio to the next level")
                    .font(.system(size: 16))
                    .foregroundColor(Theme.textSecondary)
                    .padding(.top, 8)
            }
            .padding(.trailing, 40)

            Spacer().frame(height: 32)

            PrimaryButton(text: "Create Wallet", onClick: onCreateWallet)
            Spacer().frame(height: 12)
            SecondaryButton(text: "Import Wallet", onClick: onImportWallet)

            Spacer().frame(height: 48)
        }
        .padding(24)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}
