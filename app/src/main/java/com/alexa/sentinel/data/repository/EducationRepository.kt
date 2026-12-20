package com.alexa.sentinel.data.repository

import com.alexa.sentinel.domain.model.QuizQuestion
import com.alexa.sentinel.domain.model.SafetyGuide

class EducationRepository {

    val guides: List<SafetyGuide> = listOf(
        SafetyGuide(
            id = "phishing",
            title = "Phishing & Credential Theft",
            subtitle = "Spotting fake alerts, login pages, and spoofed links",
            summary = "Phishing messages imitate trusted banks, apps, or services to push you into opening a deceptive link and entering passwords, card numbers, or one-time codes.",
            warningSigns = listOf(
                "Urgent warnings claiming your account will be locked or suspended today.",
                "Links using lookalike spellings, unfamiliar domains, or shortened URLs.",
                "Generic greetings paired with unexpected requests to verify personal details.",
                "Attachments or links asking you to re-enter passwords outside the official app."
            ),
            defensiveActions = listOf(
                "Close the message and open the official app or type the known website address yourself.",
                "Check the registered domain name carefully—do not trust HTTPS padlocks alone.",
                "Use unique passwords and enable two-factor authentication on important accounts."
            ),
            checklist = listOf(
                "Verified the sender through a separate, known channel",
                "Inspected the full hostname before opening any link",
                "Checked whether the request exists inside the official app"
            ),
            tags = listOf("phishing", "links", "email", "sms", "login")
        ),
        SafetyGuide(
            id = "impersonation",
            title = "Identity Impersonation",
            subtitle = "When callers or messages pretend to be officials or contacts",
            summary = "Fraudsters impersonate bank staff, law enforcement, government offices, courier teams, or even friends using a new number to manufacture urgency and trust.",
            warningSigns = listOf(
                "Unexpected claims of legal trouble, warrants, or 'digital arrest' over a call or message.",
                "Messages saying a friend or relative lost their phone and urgently needs money.",
                "Instructions to stay on the line and not tell family members or bank staff."
            ),
            defensiveActions = listOf(
                "Pause and end the conversation if you feel pressured or threatened.",
                "Verify directly with your friend or the organisation using a previously saved contact.",
                "Do not transfer money to prove innocence or verify identity."
            ),
            checklist = listOf(
                "Called back on a previously saved, trusted number",
                "Spoke with a trusted family member or colleague before acting",
                "Refused requests to keep the conversation secret"
            ),
            tags = listOf("impersonation", "police", "bank", "family", "caller")
        ),
        SafetyGuide(
            id = "upi_payment",
            title = "UPI & Payment Fraud Awareness",
            subtitle = "Safe rules for collect requests, PINs, and unexpected refunds",
            summary = "Many payment scams exploit confusion between receiving money and sending money. Entering a UPI PIN always authorises an outgoing debit from your account.",
            warningSigns = listOf(
                "Someone asks you to enter your UPI PIN to receive a refund, prize, or payment.",
                "Unexpected collect requests accompanied by instructions to tap 'Approve'.",
                "Requests to pay a small 'verification fee' or 'processing fee' upfront."
            ),
            defensiveActions = listOf(
                "Never enter your UPI PIN or approve a collect request to receive money.",
                "Verify buyer or seller details carefully inside your payment app before sending funds.",
                "Decline and ignore unexpected payment requests from unfamiliar handles."
            ),
            checklist = listOf(
                "Confirmed I am not entering a PIN to 'receive' funds",
                "Read the payment direction and recipient name carefully",
                "Checked for unexpected fees before proceeding"
            ),
            tags = listOf("upi", "payment", "refund", "collect", "pin", "money")
        ),
        SafetyGuide(
            id = "fake_jobs",
            title = "Fake Job & Task Offers",
            subtitle = "Identifying unrealistic remote work and deposit-based task scams",
            summary = "Scammers recruit victims with unsolicited offers of high daily pay for liking videos, rating products, or simple tasks, then ask for deposits to unlock larger payouts.",
            warningSigns = listOf(
                "Guaranteed high daily income for minimal effort and no interview process.",
                "Moving conversations immediately to messaging apps for 'task assignments'.",
                "Asking you to pay a registration fee, training fee, or task deposit before withdrawal."
            ),
            defensiveActions = listOf(
                "Research the employer independently via its official website and verified job portals.",
                "Legitimate employers do not ask candidates to pay money to unlock wages or tasks.",
                "Avoid sharing identity documents before confirming a genuine hiring process."
            ),
            checklist = listOf(
                "Confirmed the company exists independently outside the message",
                "Refused any upfront deposit, registration, or task fee",
                "Avoided sharing sensitive ID photos with unverified recruiters"
            ),
            tags = listOf("job", "work from home", "task", "telegram", "salary")
        ),
        SafetyGuide(
            id = "delivery_scams",
            title = "Delivery & Courier Scams",
            subtitle = "Handling fake parcel holds, address updates, and customs fees",
            summary = "Fake delivery alerts claim a package is stuck or undeliverable and include links to collect small redelivery fees or harvest card and address information.",
            warningSigns = listOf(
                "Messages about a parcel you did not order or cannot match to a recent purchase.",
                "Requests to click a short link to update your address or pay a small fee.",
                "Vague tracking numbers that do not work on the official courier's website."
            ),
            defensiveActions = listOf(
                "Check order tracking strictly inside the shopping app or official courier site.",
                "Never enter card details or OTPs from a link inside an unexpected delivery alert."
            ),
            checklist = listOf(
                "Checked my actual orders inside the shopping app",
                "Ignored links requesting address updates or small fees",
                "Verified tracking numbers manually on official sites"
            ),
            tags = listOf("delivery", "parcel", "courier", "customs", "package")
        ),
        SafetyGuide(
            id = "account_security",
            title = "Account Security Fundamentals",
            subtitle = "Practical habits that reduce takeover and data-exposure risk",
            summary = "Strong account hygiene limits the damage even if a message slips past your attention or a password is exposed elsewhere.",
            warningSigns = listOf(
                "Reusing the same password across email, banking, and shopping apps.",
                "Approving unexpected login prompts or two-factor requests you did not trigger.",
                "Installing apps shared as APK files outside official app stores."
            ),
            defensiveActions = listOf(
                "Use long, unique passphrases—ideally managed by a reputable password manager.",
                "Turn on multi-factor authentication, preferring authenticator apps when available.",
                "Keep your operating system and apps updated from official stores."
            ),
            checklist = listOf(
                "Email and financial accounts have unique passwords",
                "Multi-factor authentication is enabled on critical accounts",
                "Unfamiliar remote-access apps are not installed"
            ),
            tags = listOf("account", "password", "2fa", "mfa", "security", "apk")
        ),
        SafetyGuide(
            id = "social_engineering",
            title = "Social Engineering Tactics",
            subtitle = "Recognising urgency, fear, curiosity, and authority manipulation",
            summary = "Social engineering targets human decision-making rather than software flaws. It relies on emotions such as panic, excitement, politeness, or fear of missing out.",
            warningSigns = listOf(
                "Artificial deadlines forcing you to decide in minutes.",
                "Appeals to secrecy ('do not tell anyone') to prevent reality-checking.",
                "Emotional extremes: sudden windfalls, legal threats, or family emergencies."
            ),
            defensiveActions = listOf(
                "Slow down—any legitimate request can withstand a few minutes of verification.",
                "Talk to someone you trust before responding to high-stakes requests.",
                "Separate the sender's urgency from your own verification steps."
            ),
            checklist = listOf(
                "Paused before responding to an urgent or emotional message",
                "Asked myself whether a trusted organisation behaves this way",
                "Cross-checked the claim independently"
            ),
            tags = listOf("social engineering", "urgency", "fear", "manipulation", "psychology")
        ),
        SafetyGuide(
            id = "qr_codes",
            title = "Suspicious QR Codes",
            subtitle = "Why scanning untrusted QR codes can trigger payments or phishing",
            summary = "QR codes simply encode text such as web links or payment requests. Because humans cannot read them directly, attackers use them to hide malicious URLs or outgoing payments.",
            warningSigns = listOf(
                "A buyer or stranger sends a QR code claiming you must scan it to receive money.",
                "Printed stickers pasted loosely over legitimate QR codes at counters or parking meters.",
                "Unexpected QR codes in emails or chats asking you to sign in or claim rewards."
            ),
            defensiveActions = listOf(
                "Preview the destination link or payment details before confirming any QR action.",
                "Remember that receiving money via UPI never requires scanning a QR code and entering a PIN.",
                "Inspect physical QR stickers for tampering before paying."
            ),
            checklist = listOf(
                "Confirmed why a QR code is needed before scanning",
                "Previewed the decoded URL or merchant name carefully",
                "Declined QR codes sent to 'receive' a payment or refund"
            ),
            tags = listOf("qr", "scan", "payment", "stickers", "links")
        ),
        SafetyGuide(
            id = "after_sharing",
            title = "After Sharing Sensitive Information",
            subtitle = "Calm, practical steps if you accidentally clicked or disclosed details",
            summary = "If you realise you shared an OTP, password, card number, or opened a suspicious link, quick containment limits potential harm.",
            warningSigns = listOf(
                "Unrecognised login alerts, password reset notices, or transaction messages.",
                "A phone behaving unusually after installing an unknown APK or remote-access app.",
                "Missing access to your email, messaging, or banking apps."
            ),
            defensiveActions = listOf(
                "Change affected passwords immediately from a trusted device, starting with email and banking.",
                "Contact your bank or card issuer using the official app or the number printed on your physical card to lock or review accounts.",
                "Revoke active sessions, enable multi-factor authentication, and uninstall any unknown apps installed at a caller's request.",
                "Consider reporting fraud through your local official cyber-crime or banking dispute channels."
            ),
            checklist = listOf(
                "Changed passwords on affected and reused accounts",
                "Reviewed recent transactions and signed-in devices",
                "Removed any unknown apps or remote-access tools",
                "Alerted the relevant bank or service via official channels"
            ),
            tags = listOf("recovery", "response", "otp", "hacked", "breach", "help")
        )
    )

    val quizQuestions: List<QuizQuestion> = listOf(
        QuizQuestion(
            id = "q1",
            scenario = "You receive a message: 'Your bank KYC expires in 2 hours. Tap bit.ly/kyc-fix and enter your OTP to keep your account active.' What is the safest response?",
            options = listOf(
                "Tap the link quickly to see if it looks like your bank",
                "Ignore the link and check your account status directly in the official bank app",
                "Reply asking them to send a longer link"
            ),
            correctIndex = 1,
            explanation = "This combines artificial urgency, a shortened URL, an account-suspension threat, and a request for an OTP. Always verify inside the official app."
        ),
        QuizQuestion(
            id = "q2",
            scenario = "A buyer messaging about an online listing says they will pay via UPI and asks you to enter your UPI PIN after scanning a QR code they sent to 'receive' the amount.",
            options = listOf(
                "Scan it only if the amount shown looks correct",
                "Decline—you never need to enter your UPI PIN or scan a QR code to receive money",
                "Enter the PIN once and cancel if it deducts money"
            ),
            correctIndex = 1,
            explanation = "Entering a UPI PIN authorises money leaving your account, never money coming in."
        ),
        QuizQuestion(
            id = "q3",
            scenario = "A website address begins with 'https://'. Does that prove the site is genuine and safe to log in to?",
            options = listOf(
                "Yes, HTTPS means the company has been verified as legitimate",
                "No, HTTPS only encrypts the connection; phishing sites frequently use HTTPS too",
                "Yes, as long as there is a padlock icon"
            ),
            correctIndex = 1,
            explanation = "HTTPS protects data in transit from eavesdropping, but attackers routinely obtain certificates for fake domains."
        ),
        QuizQuestion(
            id = "q4",
            scenario = "An unsolicited message offers Rs. 3,000 per day for liking videos and asks you to join a chat group and pay a small refundable deposit to unlock withdrawals.",
            options = listOf(
                "Pay the small deposit to test if it works",
                "Recognise it as a likely task/job scam and do not send money",
                "Share your bank details so they can deposit first"
            ),
            correctIndex = 1,
            explanation = "Legitimate employers do not ask workers to pay deposits or fees to unlock earnings."
        ),
        QuizQuestion(
            id = "q5",
            scenario = "A caller claiming to be from a government agency says there is a legal case against you and tells you not to hang up or tell anyone while you transfer funds for 'verification'.",
            options = listOf(
                "Stay on the call so you do not get into trouble",
                "Hang up, avoid transferring funds, and verify independently with trusted people or official local channels",
                "Install a screen-sharing app so they can check your device"
            ),
            correctIndex = 1,
            explanation = "Isolation, legal threats, and demands for immediate payment or remote access are hallmark coercion tactics."
        )
    )
}
