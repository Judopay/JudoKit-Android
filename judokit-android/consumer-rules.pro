# ============================================================================
# JudoKit-Android SDK - Consumer R8/ProGuard rules
# ============================================================================
# These rules ship inside the AAR and apply to every app that uses the SDK.
# Keep them narrow: name the classes that are accessed via reflection rather
# than keeping whole packages, so that R8 can still shrink, optimise and
# obfuscate everything else.
#
# Rules that dependencies already bundle are not repeated here:
#   - Gson:     TypeToken, @SerializedName fields, JsonSerializer/Deserializer
#               constructors, Signature/annotation attributes
#   - Retrofit: service interfaces, Call/Response, suspend functions
#   - Room:     RoomDatabase subclasses (the generated _Impl classes)
#   - AAPT:     the activity, fragments and views referenced from XML
# ============================================================================

# ----------------------------------------------------------------------------
# Gson models
# ----------------------------------------------------------------------------
# Gson reads and writes these classes by reflection, and most of their fields
# have no @SerializedName, so the field names are the JSON keys and must not be
# renamed. The list holds every type reachable from a Retrofit request or
# response body or from a direct Gson call in the SDK. When you add a model
# that Gson serialises, add it here (or add @SerializedName to every field).
#
# -keepclassmembers only applies when the app actually uses the class, so code
# paths the app never touches (Google Pay, for example) can still be removed.
# Keeping the constructors tells R8 the classes are instantiated (by Gson), so
# full mode doesn't make them abstract or assume their fields are never set.
-keepclassmembers class
    com.judopay.judokit.android.api.error.ApiError,
    com.judopay.judokit.android.api.error.ApiErrorDetail,
    com.judopay.judokit.android.api.model.Browser,
    com.judopay.judokit.android.api.model.ConsumerDevice,
    com.judopay.judokit.android.api.model.EnhancedPaymentDetail,
    com.judopay.judokit.android.api.model.SDKInfo,
    com.judopay.judokit.android.api.model.ThreeDSecure,
    com.judopay.judokit.android.api.model.request.Address,
    com.judopay.judokit.android.api.model.request.CheckCardRequest,
    com.judopay.judokit.android.api.model.request.Complete3DS2Request,
    com.judopay.judokit.android.api.model.request.DeviceDetails,
    com.judopay.judokit.android.api.model.request.GooglePayRequest,
    com.judopay.judokit.android.api.model.request.GooglePayWallet,
    com.judopay.judokit.android.api.model.request.PaymentRequest,
    com.judopay.judokit.android.api.model.request.PreAuthGooglePayRequest,
    com.judopay.judokit.android.api.model.request.PreAuthRequest,
    com.judopay.judokit.android.api.model.request.PreAuthTokenRequest,
    com.judopay.judokit.android.api.model.request.SaveCardRequest,
    com.judopay.judokit.android.api.model.request.TokenRequest,
    com.judopay.judokit.android.api.model.request.recommendation.PaymentMethodCipher,
    com.judopay.judokit.android.api.model.request.recommendation.RecommendationPaymentMethod,
    com.judopay.judokit.android.api.model.request.recommendation.RecommendationRequest,
    com.judopay.judokit.android.api.model.request.threedsecure.DeviceRenderOptions,
    com.judopay.judokit.android.api.model.request.threedsecure.EphemeralPublicKey,
    com.judopay.judokit.android.api.model.request.threedsecure.SdkParameters,
    com.judopay.judokit.android.api.model.request.threedsecure.ThreeDSecureTwo,
    com.judopay.judokit.android.api.model.response.CReqParameters,
    com.judopay.judokit.android.api.model.response.CardToken,
    com.judopay.judokit.android.api.model.response.Consumer,
    com.judopay.judokit.android.api.model.response.NetworkTokenisationDetails,
    com.judopay.judokit.android.api.model.response.Receipt,
    com.judopay.judokit.android.api.model.response.Risks,
    com.judopay.judokit.android.api.model.response.ThreeDSecure,
    com.judopay.judokit.android.api.model.response.VirtualPan,
    com.judopay.judokit.android.api.model.response.cdn.DsCertEntry,
    com.judopay.judokit.android.api.model.response.cdn.DsCertsCache,
    com.judopay.judokit.android.api.model.response.cdn.DsCertsResponse,
    com.judopay.judokit.android.api.model.response.recommendation.RecommendationData,
    com.judopay.judokit.android.api.model.response.recommendation.RecommendationResponse,
    com.judopay.judokit.android.api.model.response.recommendation.TransactionOptimisation,
    com.judopay.judokit.android.model.PrimaryAccountDetails,
    com.judopay.judokit.android.model.googlepay.GPayPaymentGatewayParameters,
    com.judopay.judokit.android.model.googlepay.GooglePayAddress,
    com.judopay.judokit.android.model.googlepay.GooglePayBillingAddressParameters,
    com.judopay.judokit.android.model.googlepay.GooglePayCardInfo,
    com.judopay.judokit.android.model.googlepay.GooglePayCardParameters,
    com.judopay.judokit.android.model.googlepay.GooglePayDeferredTransactionInfo,
    com.judopay.judokit.android.model.googlepay.GooglePayDisplayItem,
    com.judopay.judokit.android.model.googlepay.GooglePayIntroductoryPeriodInfo,
    com.judopay.judokit.android.model.googlepay.GooglePayIsReadyToPayRequest,
    com.judopay.judokit.android.model.googlepay.GooglePayMerchantInfo,
    com.judopay.judokit.android.model.googlepay.GooglePayPaymentData,
    com.judopay.judokit.android.model.googlepay.GooglePayPaymentDataRequest,
    com.judopay.judokit.android.model.googlepay.GooglePayPaymentMethod,
    com.judopay.judokit.android.model.googlepay.GooglePayPaymentMethodData,
    com.judopay.judokit.android.model.googlepay.GooglePayPaymentMethodTokenizationData,
    com.judopay.judokit.android.model.googlepay.GooglePayPaymentMethodTokenizationSpecification,
    com.judopay.judokit.android.model.googlepay.GooglePayRecurrencePeriodItem,
    com.judopay.judokit.android.model.googlepay.GooglePayRecurringTransactionInfo,
    com.judopay.judokit.android.model.googlepay.GooglePayShippingAddressParameters,
    com.judopay.judokit.android.model.googlepay.GooglePayTransactionInfo,
    com.judopay.judokit.android.ui.cardentry.model.Country {
    !static !transient <fields>;
    <init>(...);
}

# Gson matches enum constants by their fields, so keep the constants of the
# enums that appear in the models above.
-keepclassmembers enum
    com.judopay.judokit.android.api.model.request.threedsecure.SdkUiType,
    com.judopay.judokit.android.api.model.response.AcsInterface,
    com.judopay.judokit.android.api.model.response.recommendation.RecommendationAction,
    com.judopay.judokit.android.model.CardNetwork,
    com.judopay.judokit.android.model.ChallengeRequestIndicator,
    com.judopay.judokit.android.model.ScaExemption,
    com.judopay.judokit.android.model.googlepay.GooglePayAddressFormat,
    com.judopay.judokit.android.model.googlepay.GooglePayAuthMethod,
    com.judopay.judokit.android.model.googlepay.GooglePayCheckoutOption,
    com.judopay.judokit.android.model.googlepay.GooglePayDisplayItemStatus,
    com.judopay.judokit.android.model.googlepay.GooglePayDisplayItemType,
    com.judopay.judokit.android.model.googlepay.GooglePayPaymentMethodType,
    com.judopay.judokit.android.model.googlepay.GooglePayPriceStatus,
    com.judopay.judokit.android.model.googlepay.GooglePayRecurrencePeriod,
    com.judopay.judokit.android.model.googlepay.GooglePayTokenizationSpecificationType {
    public static final <fields>;
}

# ----------------------------------------------------------------------------
# Navigation
# ----------------------------------------------------------------------------
# Navigation loads app:argType classes by name with Class.forName.
-keepnames class com.judopay.judokit.android.ui.cardentry.model.CardEntryOptions

# ----------------------------------------------------------------------------
# Parcelable
# ----------------------------------------------------------------------------
# Parcel.readParcelable looks up CREATOR by reflection.
-keepclassmembers class com.judopay.judokit.android.** implements android.os.Parcelable {
    public static final ** CREATOR;
}

# ----------------------------------------------------------------------------
# Optional dependencies
# ----------------------------------------------------------------------------
# Ravelin encryption is detected at runtime and doesn't have to be present.
-dontwarn com.ravelin.**
