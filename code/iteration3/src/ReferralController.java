public class ReferralController {
    ReferralDB referralDB;

    public ReferralController(ReferralDB referralDB) {
        this.referralDB = referralDB;
    }

    public String createReferral(Referral r) throws Exception {
        String err = OCL.checkReferral(r);
        if (err == null) referralDB.addReferral(r);
        return err;
    }
}
